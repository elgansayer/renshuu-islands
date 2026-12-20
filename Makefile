# Shima Sanpo: one entry point to test, build, install over adb and publish to Google Play.
# `make` or `make help` lists the targets. Variables go on the command line:
#   make install SERIAL=R5CT1234        make bundle VERSION=1.0.0
#   make publish VERSION=1.0.1 TRACK=alpha

SHELL := /bin/bash
.SHELLFLAGS := -euo pipefail -c
.ONESHELL:
.SILENT:
.DEFAULT_GOAL := help

PACKAGE  := com.elgansayer.shimasanpo
ANDROID  := android
GRADLE   := $(ANDROID)/gradlew -p $(ANDROID) --console=plain
SDK      := $(or $(ANDROID_HOME),$(ANDROID_SDK_ROOT),$(shell sed -n 's/^sdk\.dir=//p' $(ANDROID)/local.properties 2>/dev/null))
ADB      := $(if $(wildcard $(SDK)/platform-tools/adb),$(SDK)/platform-tools/adb,adb)
SERIAL   ?=
ADB_S    := $(ADB) $(if $(SERIAL),-s $(SERIAL))

VERSION  ?=
# Version codes are major*10000 + minor*100 + patch (1.0.0 -> 10000), as in .github/workflows/release.yml.
VERSION_CODE = $(shell echo '$(VERSION)' | awk -F. '{ printf "%d", $$1 * 10000 + $$2 * 100 + $$3 }')
TRACK    ?= internal
STATUS   ?= completed
FRACTION ?=
PLAY_KEY ?= $(HOME)/.config/shima-sanpo/play-service-account.json
METADATA := $(ANDROID)/fastlane/metadata/android
NOTES    = $(METADATA)/en-GB/changelogs/$(VERSION_CODE).txt
DIST     := dist
AAB      = $(DIST)/shima-sanpo-$(VERSION).aab
PY       := uv run -q --python 3.12 --with google-auth --with requests
PUBLISH  := $(PY) python -I $(ANDROID)/tools/play_publish.py
BUNDLETOOL_JAR ?= $(HOME)/.local/opt/bundletool/bundletool.jar
SIGNING  := $(or $(GRADLE_USER_HOME),$(HOME)/.gradle)/gradle.properties

.PHONY: help test test-device test-publish build install install-release uninstall devices pair connect \
        logs bundle publish listing art tag clean need-version

help: ## List the targets
	@awk 'BEGIN { FS = ":.*## " } /^[a-z-]+:.*## / { printf "  make %-16s %s\n", $$1, $$2 }' $(MAKEFILE_LIST)

# ---- Check ----------------------------------------------------------------------------------

test: ## Unit tests and lint
	$(GRADLE) testDebugUnitTest lintDebug

test-device: ## Instrumented tests on SERIAL. Gradle UNINSTALLS the app and its data afterwards
	$(if $(SERIAL),export ANDROID_SERIAL=$(SERIAL))
	$(GRADLE) connectedDebugAndroidTest

test-publish: ## Offline test of the Play upload script against a mock API
	uv run -q --python 3.12 --with google-auth --with requests --with cryptography python -I $(ANDROID)/tools/test_play_publish.py

# ---- Phone ----------------------------------------------------------------------------------

build: ## Debug APK
	$(GRADLE) assembleDebug

install: ## Build the debug APK and install it on the phone over adb, keeping its data (SERIAL=...)
	./install.sh $(SERIAL)

install-release: need-version ## Install the shrunk, upload-key-signed release build to smoke-test R8 (VERSION=x.y.z)
	$(GRADLE) assembleRelease -PriVersionCode=$(VERSION_CODE) -PriVersionName=$(VERSION)
	apk=$(ANDROID)/app/build/outputs/apk/release/app-release.apk
	[ -f "$$apk" ] || { echo "No signed release APK: set the ri* signing properties (android/docs/PLAY-STORE.md)."; exit 1; }
	if ! out=$$($(ADB_S) install -r "$$apk" 2>&1); then
	  echo "$$out"
	  case "$$out" in *UPDATE_INCOMPATIBLE*) echo "A debug build (another signing key) is installed. Back up in the app, then 'make uninstall' first.";; esac
	  case "$$out" in *VERSION_DOWNGRADE*) echo "A newer version code is installed. Use a higher VERSION, or 'make uninstall' first.";; esac
	  exit 1
	fi
	$(ADB_S) shell am start -n $(PACKAGE)/.MainActivity >/dev/null
	echo "Installed release $(VERSION) ($(VERSION_CODE)). Afterwards, 'make install' needs 'make uninstall' first (different key, lower version code)."

uninstall: ## Remove the app from the phone. This DELETES its progress; back up in the app first
	$(ADB_S) uninstall $(PACKAGE)

devices: ## List phones and emulators adb can see
	$(ADB) devices -l

pair: ## Pair with a phone over Wi-Fi: PAIR=ip:port CODE=123456 (Developer options > Wireless debugging)
	[ -n "$(PAIR)" ] && [ -n "$(CODE)" ] || { echo "Usage: make pair PAIR=192.168.1.20:37011 CODE=123456"; exit 1; }
	$(ADB) pair $(PAIR) $(CODE)

connect: ## Connect to a paired phone over Wi-Fi: PHONE=ip:port, then use SERIAL=ip:port
	[ -n "$(PHONE)" ] || { echo "Usage: make connect PHONE=192.168.1.20:41234"; exit 1; }
	$(ADB) connect $(PHONE)

logs: ## Follow the app's log on the phone (it must be running)
	pid=$$($(ADB_S) shell pidof -s $(PACKAGE) | tr -d '\r') || { echo "Shima Sanpo is not running."; exit 1; }
	$(ADB_S) logcat --pid="$$pid"

install-bundle: bundle ## Install the Play bundle split for this phone, as Play delivers it, via bundletool (VERSION=x.y.z)
	[ -f "$(BUNDLETOOL_JAR)" ] || { echo "No bundletool at $(BUNDLETOOL_JAR): download bundletool-all-*.jar from github.com/google/bundletool/releases there, or pass BUNDLETOOL_JAR=path."; exit 1; }
	prop() { sed -n "s/^$$1=//p" "$(SIGNING)" | tail -1; }
	tmp=$$(mktemp -d); trap 'rm -rf "$$tmp"' EXIT
	(umask 077; prop riStorePassword > "$$tmp/store"; prop riKeyPassword > "$$tmp/key")
	device=$(if $(SERIAL),--device-id=$(SERIAL))
	java -jar "$(BUNDLETOOL_JAR)" build-apks --bundle=$(AAB) --output="$$tmp/app.apks" \
	  --connected-device $$device --adb="$(ADB)" --ks="$$(prop riStoreFile)" \
	  --ks-key-alias="$$(prop riKeyAlias)" --ks-pass=file:"$$tmp/store" --key-pass=file:"$$tmp/key"
	if ! out=$$(java -jar "$(BUNDLETOOL_JAR)" install-apks --apks="$$tmp/app.apks" $$device --adb="$(ADB)" 2>&1); then
	  echo "$$out"
	  case "$$out" in *UPDATE_INCOMPATIBLE*) echo "A debug build (another signing key) is installed. Back up in the app, then 'make uninstall' first.";; esac
	  case "$$out" in *VERSION_DOWNGRADE*) echo "A newer version code is installed. Use a higher VERSION, or 'make uninstall' first.";; esac
	  exit 1
	fi
	$(ADB_S) shell am start -n $(PACKAGE)/.MainActivity >/dev/null
	echo "Installed the $(VERSION) bundle ($(VERSION_CODE)) as Play would split it for this device."

# ---- Google Play ----------------------------------------------------------------------------

bundle: need-version ## Signed Play bundle in dist/ (VERSION=x.y.z)
	$(GRADLE) bundleRelease -PriVersionCode=$(VERSION_CODE) -PriVersionName=$(VERSION)
	mkdir -p $(DIST)
	cp -f $(ANDROID)/app/build/outputs/bundle/release/app-release.aab $(AAB)
	keytool -printcert -jarfile $(AAB) | grep -q SHA256 || { echo "$(AAB) is unsigned: set the ri* signing properties."; exit 1; }
	echo "$(AAB): version $(VERSION), code $(VERSION_CODE), signed with $$(keytool -printcert -jarfile $(AAB) | sed -n 's/^.*SHA256: //p' | head -1)"

publish: bundle ## Build and upload to Play: TRACK=internal|alpha|beta|production STATUS=completed|draft|inProgress FRACTION=0.1
	[ -f "$(NOTES)" ] || echo "No release notes at $(NOTES); uploading without notes."
	$(PUBLISH) bundle --key "$(PLAY_KEY)" --aab $(AAB) --track $(TRACK) --status $(STATUS) \
	  $(if $(FRACTION),--fraction $(FRACTION)) --notes $(NOTES)

listing: ## Upload the store listing text; IMAGES=1 also replaces icon, feature graphic and screenshots
	$(PUBLISH) listing --key "$(PLAY_KEY)" --metadata $(METADATA) $(if $(IMAGES),--images)

art: ## Re-render the store icon and feature graphic from android/store-art/*.svg
	$(ANDROID)/store-art/render.sh

tag: need-version ## Tag vVERSION and push it; GitHub Actions then builds the bundle
	git tag -a v$(VERSION) -m "Shima Sanpo $(VERSION)"
	git push origin v$(VERSION)

clean: ## Remove build outputs and dist/
	$(GRADLE) clean
	rm -rf $(DIST)

need-version:
	[[ "$(VERSION)" =~ ^[0-9]+\.[0-9]{1,2}\.[0-9]{1,2}$$ ]] || { echo "Set VERSION=major.minor.patch, e.g. VERSION=1.0.0"; exit 1; }

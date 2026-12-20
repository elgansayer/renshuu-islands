# Shima Sanpo: one entry point to test, build, install over adb and publish to Google Play.
# `make` or `make help` lists the targets. Variables go on the command line:
#   make install SERIAL=R5CT1234        make bundle VERSION=1.0.0
#   make prepare                        make release TRACK=alpha
# VERSION defaults to the patch after the last vX.Y.Z tag (1.0.0 before the first tag).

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

LAST_TAG := $(shell git describe --tags --abbrev=0 --match 'v[0-9]*' 2>/dev/null)
VERSION  ?= $(shell echo '$(patsubst v%,%,$(LAST_TAG))' | awk -F. 'NF == 3 { printf "%d.%d.%d", $$1, $$2, $$3 + 1; next } { print "1.0.0" }')
# Version codes are major*10000 + minor*100 + patch (1.0.0 -> 10000), as in .github/workflows/release.yml.
VERSION_CODE = $(shell echo '$(VERSION)' | awk -F. '{ printf "%d", $$1 * 10000 + $$2 * 100 + $$3 }')
TRACK    ?= internal
STATUS   ?= completed
FRACTION ?=
PLAY_KEY ?= $(HOME)/.config/shima-sanpo/play-service-account.json
METADATA := $(ANDROID)/fastlane/metadata/android
NOTES    = $(METADATA)/en-GB/changelogs/$(VERSION_CODE).txt
SHOTS_DIR := $(METADATA)/en-GB/images/phoneScreenshots
SCREENSHOTS ?= 1
THEME    ?= dark
DIST     := dist
AAB      = $(DIST)/shima-sanpo-$(VERSION).aab
PY       := uv run -q --python 3.12 --with google-auth --with requests
PUBLISH  := $(PY) python -I $(ANDROID)/tools/play_publish.py
BUNDLETOOL_JAR ?= $(HOME)/.local/opt/bundletool/bundletool.jar
SIGNING  := $(or $(GRADLE_USER_HOME),$(HOME)/.gradle)/gradle.properties

.PHONY: help test test-device test-publish build install install-release install-bundle uninstall devices \
        pair connect logs screenshots changelog prepare release bundle publish listing art tag clean need-version

help: ## List the targets
	@awk 'BEGIN { FS = ":.*## " } /^[a-z-]+:.*## / { printf "  make %-16s %s\n", $$1, $$2 }' $(MAKEFILE_LIST)

# ---- Check ----------------------------------------------------------------------------------

test: ## Unit tests and lint
	$(GRADLE) testDebugUnitTest lintDebug

test-device: ## Instrumented tests on SERIAL. Gradle UNINSTALLS the app and its data afterwards
	$(if $(SERIAL),export ANDROID_SERIAL=$(SERIAL))
	$(GRADLE) connectedDebugAndroidTest

test-publish: ## Offline tests of the release scripts: Play upload (mock API) and release notes
	uv run -q --python 3.12 --with google-auth --with requests --with cryptography \
	  python -I -m unittest discover -s $(ANDROID)/tools -p 'test_*.py'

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

# ---- Release --------------------------------------------------------------------------------

screenshots: install ## Retake the Play screenshots on the phone from the current code (SERIAL=..., THEME=dark|light)
	python3 -I $(ANDROID)/tools/store_shots.py --out $(SHOTS_DIR) --adb "$(ADB)" --theme $(THEME) $(if $(SERIAL),--serial $(SERIAL))

changelog: need-version ## Draft VERSION's release notes from pull requests merged since the last tag (FORCE=1 redrafts)
	python3 -I $(ANDROID)/tools/changelog.py --out $(NOTES) $(if $(FORCE),--force)

prepare: need-version ## Get VERSION ready: tests, new screenshots (SCREENSHOTS=0 skips), release notes, signed bundle
	echo "Preparing $(VERSION) ($(VERSION_CODE)); last tag: $(or $(LAST_TAG),none)"
	$(MAKE) --no-print-directory test
	if [ "$(SCREENSHOTS)" != 0 ]; then $(MAKE) --no-print-directory screenshots; else echo "Keeping the current screenshots."; fi
	$(MAKE) --no-print-directory changelog VERSION=$(VERSION)
	$(MAKE) --no-print-directory bundle VERSION=$(VERSION)
	echo
	git status --short -- $(METADATA)
	echo "Check the notes and screenshots above, commit them (PR to main), then: make release VERSION=$(VERSION) TRACK=$(TRACK)"

release: need-version ## Publish VERSION to TRACK: bundle, notes, listing and screenshots, then tag vVERSION
	[ -z "$$(git status --porcelain -- $(METADATA))" ] || { git status --short -- $(METADATA); echo "Commit these store files first."; exit 1; }
	[ -f "$(NOTES)" ] || { echo "No release notes at $(NOTES): run 'make prepare' or 'make changelog'."; exit 1; }
	if git rev-parse -q --verify "refs/tags/v$(VERSION)" >/dev/null; then echo "v$(VERSION) is already tagged."; exit 1; fi
	$(MAKE) --no-print-directory publish VERSION=$(VERSION)
	$(MAKE) --no-print-directory listing IMAGES=1
	$(MAKE) --no-print-directory tag VERSION=$(VERSION)
	echo "Released $(VERSION) ($(VERSION_CODE)) to $(TRACK)."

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

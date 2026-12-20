package com.elgansayer.shimasanpo.ui.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import com.elgansayer.shimasanpo.ui.LinkRow
import com.elgansayer.shimasanpo.ui.Page
import com.elgansayer.shimasanpo.ui.theme.Ri

/** The Study tab: every study tool beyond the islands, grouped by what it trains. */
@Composable
fun StudyScreen(open: (String) -> Unit) {
    val t = Ri.c
    Page("Study") {
        Section("Learn") {
            LinkCard {
                LinkRow("Course journey", "Units, quizzes, retell and checkpoints", Icons.Filled.Map, Ri.c.green) { open("course") }
                HorizontalDivider(color = t.borderSubtle)
                LinkRow("Vocabulary", "Word list, search and drills", Icons.AutoMirrored.Filled.LibraryBooks, Ri.c.blue) { open("dictionary") }
                HorizontalDivider(color = t.borderSubtle)
                LinkRow("Kanji journey", "Learn characters with spaced reviews", Icons.Filled.Translate, Ri.c.violet) { open("kanji") }
                HorizontalDivider(color = t.borderSubtle)
                LinkRow("Exam centre", "Timed practice papers by level", Icons.Filled.School, Ri.c.amber) { open("exams") }
            }
        }
        Section("Listen and speak") {
            LinkCard {
                LinkRow("Native listening", "Timed listening to real Japanese, and how much you understood", Icons.Filled.Headphones, Ri.c.blue) { open("listening") }
                HorizontalDivider(color = t.borderSubtle)
                LinkRow("Coach (optional AI)", "Conversation practice with your own key", Icons.Filled.Forum, Ri.c.pink) { open("coach") }
                HorizontalDivider(color = t.borderSubtle)
                LinkRow("Lab (optional AI)", "Islands from transcripts or topics, sound hooks", Icons.Filled.Science, Ri.c.violet) { open("lab") }
            }
        }
        Section("Make your own") {
            LinkCard {
                LinkRow("New personal island", "Turn your own phrases into an island", Icons.Filled.AddCircleOutline, Ri.c.green) { open("builder") }
            }
        }
    }
}

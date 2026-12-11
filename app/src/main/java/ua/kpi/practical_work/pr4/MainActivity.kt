package ua.kpi.practical_work.pr4

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ua.kpi.practical_work.pr4.pz13.Pz13Screen
import ua.kpi.practical_work.pr4.pz14.Pz14Screen
import ua.kpi.practical_work.pr4.pz15.Pz15Screen
import ua.kpi.practical_work.pr4.pz16.Pz16Screen

enum class Pr4Lesson(val title: String) {
    PZ13("ПЗ №13"),
    PZ14("ПЗ №14"),
    PZ15("ПЗ №15"),
    PZ16("ПЗ №16")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                var selectedLesson by remember { mutableStateOf(Pr4Lesson.PZ13) }

                Surface(modifier = Modifier.fillMaxSize()) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Перемикач практичних занять № 13–16 для звіту
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Pr4Lesson.entries.forEach { lesson ->
                                FilterChip(
                                    selected = selectedLesson == lesson,
                                    onClick = { selectedLesson = lesson },
                                    label = { Text(lesson.title) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        HorizontalDivider()

                        Box(modifier = Modifier.fillMaxSize()) {
                            when (selectedLesson) {
                                Pr4Lesson.PZ13 -> Pz13Screen()
                                Pr4Lesson.PZ14 -> Pz14Screen()
                                Pr4Lesson.PZ15 -> Pz15Screen()
                                Pr4Lesson.PZ16 -> Pz16Screen()
                            }
                        }
                    }
                }
            }
        }
    }
}
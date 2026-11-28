package htlong.xiii.rubiklearning

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import htlong.xiii.rubiklearning.presentation.navigation.RubikApp
import htlong.xiii.rubiklearning.presentation.theme.RubikTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RubikTheme {
                RubikApp()
            }
        }
    }
}

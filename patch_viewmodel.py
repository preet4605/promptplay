import re

with open("app/src/main/java/com/promptplay/app/ui/screens/settings/SettingsViewModel.kt", "r") as f:
    content = f.read()

content = content.replace('            val summary = "Tested ${toTest.size} providers.\nPassed: $passed\nFailed: $failed\nAvg Latency: ${avgLatency}ms"', 
'            val summary = "Tested ${toTest.size} providers.\\nPassed: $passed\\nFailed: $failed\\nAvg Latency: ${avgLatency}ms"')

with open("app/src/main/java/com/promptplay/app/ui/screens/settings/SettingsViewModel.kt", "w") as f:
    f.write(content)

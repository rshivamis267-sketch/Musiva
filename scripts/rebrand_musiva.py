import os

REPLACEMENTS = {
    "How to login Spotube": "How to login Musiva",
    "by Spotube team": "by Musiva",
    "Spotube": "Musiva",
    "oss.krtirtho.spotube": "com.musiva.music",
    "https://spotube.krtirtho.dev": "https://musiva-app.netlify.app",
    "https://opencollective.com/spotube": "https://musiva-app.netlify.app/#support",
    "https://github.com/KRTirtho/spotube": "https://github.com/YOUR_GITHUB_USERNAME/Musiva",
}

TARGET_EXT = (".dart", ".xml", ".gradle", ".kts", ".arb", ".json", ".yaml")
IGNORE_DIRS = {".git", "build", ".dart_tool"}

for root, dirs, files in os.walk("."):
    dirs[:] = [d for d in dirs if d not in IGNORE_DIRS]
    for file in files:
        if file.endswith(TARGET_EXT):
            path = os.path.join(root, file)
            try:
                with open(path, "r", encoding="utf-8") as f:
                    content = f.read()
                new_content = content
                for old, new in REPLACEMENTS.items():
                    new_content = new_content.replace(old, new)
                if new_content != content:
                    with open(path, "w", encoding="utf-8") as f:
                        f.write(new_content)
            except Exception:
                pass

print("Rebranding to Musiva complete!")

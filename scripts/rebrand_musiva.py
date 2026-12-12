import os

REPLACEMENTS = {
    "How to login Spotube": "How to login Musiva",
    "by Spotube team": "by Musiva",
    "Spotube": "Musiva",
    "https://spotube.krtirtho.dev": "https://musiva-app.netlify.app",
    "https://opencollective.com/spotube": "https://musiva-app.netlify.app/#support",
}

# Sirf UI text, strings, aur theme files update hongi (Kotlin code safe rahega)
TARGET_EXT = (".xml", ".json", ".properties", ".toml")
IGNORE_DIRS = {".git", "build", ".gradle"}

for root, dirs, files in os.walk("."):
    dirs[:] = [d for d in dirs if d not in IGNORE_DIRS]
    for file in files:
        if file == "AndroidManifest.xml":
            continue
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

print("Safe Musiva rebranding complete!")

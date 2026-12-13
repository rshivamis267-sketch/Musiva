import os
import re

SKIP_DIRS = {".git", "build", ".gradle", ".idea", "wrapper"}

def clean_text(text: str) -> str:
    text = text.replace("https://spotube.krtirtho.dev", "https://musiva.app")
    text = text.replace("https://spotube.org", "https://musiva.app")
    text = text.replace("team-spotube/spotube", "rshivamis267-sketch/Musiva")
    text = text.replace("KRTirtho/Spotube", "rshivamis267-sketch/Musiva")
    text = re.sub(r'(?<![\w.])Spotube(?![\w.])', 'Musiva', text)
    text = re.sub(r'(?<![\w.])SPOTUBE(?![\w.])', 'MUSIVA', text)
    return text

def process_repository(root_dir="."):
    # 1. केवल composeResources के strings.xml और Android strings.xml बदलें
    for dirpath, dirnames, filenames in os.walk(root_dir):
        dirnames[:] = [d for d in dirnames if d not in SKIP_DIRS]
        for filename in filenames:
            filepath = os.path.join(dirpath, filename)
            if filename == "strings.xml":
                with open(filepath, "r", encoding="utf-8") as f:
                    content = f.read()
                new_content = clean_text(content)
                if new_content != content:
                    with open(filepath, "w", encoding="utf-8") as f:
                        f.write(new_content)
                    print(f"Updated XML: {filepath}")

            elif filename.endswith(".kt"):
                with open(filepath, "r", encoding="utf-8") as f:
                    lines = f.readlines()
                new_lines = []
                changed = False
                for line in lines:
                    s = line.lstrip()
                    # package, import और Res के रेफरेंस को हाथ न लगाएं
                    if s.startswith("package ") or s.startswith("import ") or "Res." in line:
                        new_lines.append(line)
                    else:
                        updated = clean_text(line)
                        if updated != line:
                            changed = True
                        new_lines.append(updated)
                if changed:
                    with open(filepath, "w", encoding="utf-8") as f:
                        f.writelines(new_lines)
                    print(f"Updated KT: {filepath}")

if __name__ == "__main__":
    process_repository()

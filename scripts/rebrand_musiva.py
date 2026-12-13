import os
import re

# जिन एक्सटेंशन में टेक्स्ट बदलना है
TARGET_EXTENSIONS = (
    ".xml", ".kt", ".kts", ".json", ".properties", ".toml", ".md", ".txt", ".desktop"
)

# जिन फोल्डर या फाइलों को नहीं छूना है (ताकि पैकेज/इम्पोर्ट न टूटें)
SKIP_DIRS = {".git", "build", ".gradle", ".idea", "wrapper"}
SKIP_FILES = {"rebrand_musiva.py", "AndroidManifest.xml"}

def replace_branding(text: str) -> str:
    # 1. URLs और GitHub रेपो रेफरेंस बदलें
    text = text.replace("https://spotube.krtirtho.dev", "https://musiva.app")
    text = text.replace("https://spotube.org", "https://musiva.app")
    text = text.replace("team-spotube/spotube", "rshivamis267-sketch/Musiva")
    text = text.replace("KRTirtho/Spotube", "rshivamis267-sketch/Musiva")

    # 2. सभी केस (Spotube, SPOTUBE, spotube) को Musiva में बदलें
    # नोट: org.spotube.spotube पैकेज इम्पोर्ट्स को सुरक्षित रखने के लिए negative lookbehind/lookahead
    text = re.sub(r'(?<![\w.])Spotube(?![\w.])', 'Musiva', text)
    text = re.sub(r'(?<![\w.])SPOTUBE(?![\w.])', 'MUSIVA', text)
    text = re.sub(r'(?<![\w.])spotube(?![\w.])', 'musiva', text)

    # 3. Compose strings.xml में खास वाक्यों को साफ करें (जैसे "How to login Spotube")
    text = text.replace("Spotube", "Musiva")
    return text

def process_repository(root_dir="."):
    updated_count = 0
    for dirpath, dirnames, filenames in os.walk(root_dir):
        dirnames[:] = [d for d in dirnames if d not in SKIP_DIRS]
        for filename in filenames:
            if filename in SKIP_FILES:
                continue
            if not filename.endswith(TARGET_EXTENSIONS):
                continue

            filepath = os.path.join(dirpath, filename)
            try:
                with open(filepath, "r", encoding="utf-8") as f:
                    content = f.read()

                # Kotlin फाइलों में package और import लाइनें सुरक्षित रखें
                if filename.endswith(".kt") or filename.endswith(".kts"):
                    lines = content.splitlines(keepends=True)
                    new_lines = []
                    for line in lines:
                        stripped = line.lstrip()
                        if stripped.startswith("package ") or stripped.startswith("import "):
                            new_lines.append(line)
                        else:
                            new_lines.append(replace_branding(line))
                    new_content = "".join(new_lines)
                else:
                    new_content = replace_branding(content)

                if new_content != content:
                    with open(filepath, "w", encoding="utf-8") as f:
                        f.write(new_content)
                    updated_count += 1
                    print(f"Updated: {filepath}")
            except Exception as e:
                print(f"Skipped {filepath}: {e}")

    print(f"\nTotal files rebranded to Musiva: {updated_count}")

if __name__ == "__main__":
    process_repository()

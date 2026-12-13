"""
Удаляет из C#- и Kotlin-кода комментарии, которые написала команда.

Что НЕ трогается:
  * сгенерированный код: Kiota-клиент (src/dotnet/UlearnApi*), файлы *.Generated.*;
  * комментарии, которые уже были в первом коммите (шаблон rider-plugin-template);
  * директивы IDE: // ReSharper disable ..., //noinspection, // @formatter:..., // language=...

Запуск (из корня репозитория):
  python scripts/strip_comments.py           - только показать, сколько и где будет удалено
  python scripts/strip_comments.py --show    - то же, плюс каждый удаляемый комментарий
  python scripts/strip_comments.py --apply   - удалить (только если в этих файлах нет незакоммиченных правок)

Откатить после --apply:  git restore .
"""

import argparse
import re
import subprocess
import sys

EXTENSIONS = (".cs", ".kt", ".kts")
EXCLUDED_PREFIXES = ("src/dotnet/UlearnApiClient/", "src/dotnet/UlearnApi/")
DIRECTIVE = re.compile(r"^(ReSharper\s+(disable|restore)\b|noinspection\b|@formatter:|language\s*=)", re.IGNORECASE)
PLACEHOLDER = "\x00"


def git(*args):
    return subprocess.run(["git", *args], capture_output=True, text=True, encoding="utf-8", check=True).stdout


# ---------- Разбор кода: находим комментарии, не путая их со строками ----------

class Lexer:
    """Ищет комментарии. Строки, символы и интерполяции пропускает, чтобы "http://..." не принять за комментарий."""

    CS_STRING_PREFIX = re.compile(r'(\$*)(@?)(\$*)"')

    def __init__(self, text, lang):
        self.t = text
        self.n = len(text)
        self.lang = lang  # "cs" или "kt"
        self.comments = []  # пары (начало, конец)

    def run(self):
        self.code(0, in_hole=False)
        return self.comments

    def code(self, i, in_hole):
        """Обычный код. in_hole: мы внутри {...} интерполяции, выходим на парной }."""
        t, n, depth = self.t, self.n, 0
        while i < n:
            c = t[i]
            nxt = t[i + 1] if i + 1 < n else ""
            if c == "/" and nxt == "/":
                end = t.find("\n", i)
                end = n if end < 0 else end
                if end > i and t[end - 1] == "\r":
                    end -= 1
                self.comments.append((i, end))
                i = end
            elif c == "/" and nxt == "*":
                end = self.block_end(i)
                self.comments.append((i, end))
                i = end
            elif c == '"' or (self.lang == "cs" and c in "$@" and self.CS_STRING_PREFIX.match(t, i)):
                i = self.cs_string(i) if self.lang == "cs" else self.kt_string(i)
            elif c == "'":
                i = self.char_literal(i)
            elif self.lang == "kt" and c == "`":
                end = t.find("`", i + 1)
                i = n if end < 0 else end + 1
            elif self.lang == "cs" and c == "#" and t[t.rfind("\n", 0, i) + 1:i].strip() == "":
                # #region, #if, #pragma: до конца строки, иначе апостроф в "#region Don't" сломал бы разбор
                end = t.find("\n", i)
                i = n if end < 0 else end
            else:
                if in_hole:
                    if c == "{":
                        depth += 1
                    elif c == "}":
                        if depth == 0:
                            return i + 1
                        depth -= 1
                i += 1
        return n

    def block_end(self, i):
        t, n = self.t, self.n
        if self.lang == "cs":
            end = t.find("*/", i + 2)
            return n if end < 0 else end + 2
        depth, j = 0, i  # в Kotlin /* */ могут быть вложенными
        while j < n:
            if t.startswith("/*", j):
                depth += 1
                j += 2
            elif t.startswith("*/", j):
                depth -= 1
                j += 2
                if depth == 0:
                    return j
            else:
                j += 1
        return n

    def char_literal(self, i):
        t = self.t
        j = i + 2 if i + 1 < self.n and t[i + 1] == "\\" else i + 1
        close = t.find("'", j + 1)
        line_end = t.find("\n", i)
        if close < 0 or (0 <= line_end < close):
            return i + 1
        return close + 1

    def cs_string(self, i):
        t, n = self.t, self.n
        m = self.CS_STRING_PREFIX.match(t, i)
        interpolated = "$" in m.group(1) + m.group(3)
        verbatim = m.group(2) == "@"
        j = m.end()  # сразу после первой кавычки
        if not verbatim and t.startswith('""', j):
            run = 1
            while j < n and t[j] == '"':
                run += 1
                j += 1
            if run == 2:
                return j  # пустая строка ""
            close = t.find('"' * run, j)  # сырая строка """..."""
            return n if close < 0 else close + run
        while j < n:
            c = t[j]
            if verbatim and c == '"':
                if t.startswith('""', j):
                    j += 2
                    continue
                return j + 1
            if not verbatim:
                if c == "\\":
                    j += 2
                    continue
                if c == '"':
                    return j + 1
                if c == "\n":
                    return j
            if interpolated and c == "{":
                if t.startswith("{{", j):
                    j += 2
                    continue
                j = self.code(j + 1, in_hole=True)
                continue
            j += 1
        return n

    def kt_string(self, i):
        t, n = self.t, self.n
        if t.startswith('"""', i):
            close = t.find('"""', i + 3)
            if close < 0:
                return n
            while close + 3 < n and t[close + 3] == '"':
                close += 1
            return close + 3
        j = i + 1
        while j < n:
            c = t[j]
            if c == "\\":
                j += 2
            elif c == '"':
                return j + 1
            elif c == "\n":
                return j
            elif c == "$" and j + 1 < n and t[j + 1] == "{":
                j = self.code(j + 2, in_hole=True)
            else:
                j += 1
        return n


def lang_of(path):
    return "cs" if path.endswith(".cs") else "kt"


def normalize(comment):
    return " ".join(comment.split())


def body(comment):
    return comment.lstrip("/*! \t").strip()


# ---------- Удаление ----------

def strip_text(text, removals):
    """Убирает комментарии, а заодно строки, на которых кроме них ничего не было."""
    out, last = [], 0
    for start, end in removals:
        out.append(text[last:start])
        out.append(PLACEHOLDER)
        last = end
    out.append(text[last:])
    marked = "".join(out)

    lines = re.split(r"(?<=\n)", marked)
    result, removed_group = [], False
    for line in lines:
        if PLACEHOLDER not in line:
            if removed_group and line.strip() == "" and (not result or result[-1].strip() == ""):
                removed_group = False
                continue  # комментарий стоял между пустыми строками: не оставляем две пустые подряд
            removed_group = False
            result.append(line)
            continue
        content = line.rstrip("\r\n")
        newline = line[len(content):]
        if content.replace(PLACEHOLDER, "").strip() == "":
            removed_group = True  # строка состояла только из комментариев
            continue
        removed_group = False
        content = re.sub(r"[ \t]*\x00+[ \t]*$", "", content)                 # хвостовой комментарий
        content = re.sub(r"^([ \t]*)\x00+[ \t]*", r"\1", content)             # комментарий перед кодом
        content = re.sub(r"[ \t]*\x00+[ \t]*", lambda m: inline_gap(content, m), content)
        result.append(content + newline)
    return "".join(result)


def inline_gap(content, m):
    left = content[m.start() - 1] if m.start() > 0 else ""
    right = content[m.end()] if m.end() < len(content) else ""
    return "" if left in "([" or right in ")],;" else " "


# ---------- Основная программа ----------

def baseline_comments():
    """Комментарии из первого коммита (шаблон проекта): их оставляем."""
    root = git("rev-list", "--max-parents=0", "HEAD").split()[0]
    texts = set()
    for path in git("ls-tree", "-r", "--name-only", root).splitlines():
        if is_target(path):
            source = git("show", f"{root}:{path}")
            texts.update(normalize(source[s:e]) for s, e in Lexer(source, lang_of(path)).run())
    return texts


def is_target(path):
    return (path.endswith(EXTENSIONS)
            and not path.startswith(EXCLUDED_PREFIXES)
            and ".Generated." not in path)


def read(path):
    raw = open(path, "rb").read()
    bom = raw.startswith(b"\xef\xbb\xbf")
    return raw[3 if bom else 0:].decode("utf-8"), bom


def write(path, text, bom):
    with open(path, "wb") as f:
        f.write((b"\xef\xbb\xbf" if bom else b"") + text.encode("utf-8"))


def main():
    parser = argparse.ArgumentParser(description="Удаляет комментарии команды из C# и Kotlin кода.")
    parser.add_argument("--apply", action="store_true", help="изменить файлы (без флага только отчёт)")
    parser.add_argument("--show", action="store_true", help="показать каждый удаляемый комментарий")
    args = parser.parse_args()

    files = [p for p in git("ls-files").splitlines() if is_target(p)]
    if args.apply:
        dirty = git("status", "--porcelain", "--", *files).strip()
        if dirty:
            sys.exit("В этих файлах есть незакоммиченные правки, сначала закоммить их (иначе не откатить):\n" + dirty)

    keep_texts = baseline_comments()
    total_removed = total_kept = changed = 0
    for path in files:
        text, bom = read(path)
        removals, kept = [], 0
        for start, end in Lexer(text, lang_of(path)).run():
            comment = text[start:end]
            if DIRECTIVE.match(body(comment)) or normalize(comment) in keep_texts:
                kept += 1
            else:
                removals.append((start, end))
        total_kept += kept
        if not removals:
            continue
        changed += 1
        total_removed += len(removals)
        print(f"{path}: удалить {len(removals)}" + (f", оставить {kept}" if kept else ""))
        if args.show:
            for start, end in removals:
                line_no = text.count("\n", 0, start) + 1
                first_line = text[start:end].splitlines()[0]
                print(f"    {line_no:>4}: {first_line[:110]}")
        if args.apply:
            write(path, strip_text(text, removals), bom)

    action = "Удалено" if args.apply else "Будет удалено"
    print(f"\n{action}: {total_removed} комментариев в {changed} файлах. "
          f"Оставлено (шаблон и директивы IDE): {total_kept}.")
    if not args.apply and total_removed:
        print("Чтобы удалить, запусти с флагом --apply.")


if __name__ == "__main__":
    main()

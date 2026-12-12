#!/usr/bin/env python3
"""
* Gera o JSON de palavras a partir dos XMLs do Dicionário Aberto e wordfreq.
* Data última atualização: 11/12/2026
"""

import argparse
import json
import re
import unicodedata
import xml.etree.ElementTree as ET
from pathlib import Path

from wordfreq import zipf_frequency


def normalize(word: str) -> str:
    decomposed = unicodedata.normalize("NFD", word)
    without_accents = "".join(char for char in decomposed if unicodedata.category(char) != "Mn")
    return without_accents.upper()


def entries(xml_path: Path):
    for _, element in ET.iterparse(xml_path, events=("end",)):
        if element.tag.rsplit("}", 1)[-1] == "orth" and element.text:
            yield element.text.strip()
        if element.tag.rsplit("}", 1)[-1] == "entry":
            element.clear()


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("xml_directory", type=Path, help="Diretório com os XMLs extraídos do Dicionário Aberto")
    parser.add_argument("output", type=Path, help="Arquivo JSON de saída")
    parser.add_argument("--minimum-zipf", type=float, default=3.5,
                        help="Frequência Zipf mínima no wordfreq (padrão: 3.5)")
    arguments = parser.parse_args()

    words = set()
    for xml_path in arguments.xml_directory.rglob("*.xml"):
        for source_word in entries(xml_path):
            word = normalize(source_word)
            if re.fullmatch(r"[A-Z]{3,15}", word) and zipf_frequency(word, "pt") >= arguments.minimum_zipf:
                words.add(word)

    if not words:
        parser.error("nenhuma palavra passou pelos filtros; confira os XMLs e o limite de frequência")

    arguments.output.parent.mkdir(parents=True, exist_ok=True)
    arguments.output.write_text(
        json.dumps(sorted(words), ensure_ascii=False, indent=2) + "\n",
        encoding="utf-8",
    )


if __name__ == "__main__":
    main()

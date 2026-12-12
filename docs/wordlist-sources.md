# Lista de palavras da forca

O backend carrega `src/backend/src/main/resources/data/hangman-words.json` na inicialização. O arquivo contém somente palavras em maiúsculas e sem acentos, para que todas as tentativas possam usar A-Z. A lista é mantida no projeto; o backend não consulta dicionários nem serviços de frequência durante uma partida.

O JSON incluído é uma seleção inicial de palavras comuns, normalizadas para o formato do jogo. O script `src/scripts/generate-hangman-wordlist.py` permite gerar ou ampliar a lista a partir dos XMLs do [Dicionário Aberto](https://dicionario-aberto.net/recursos): ele remove acentos e mantém palavras que atingem uma frequência Zipf mínima no [wordfreq](https://github.com/rspeer/wordfreq). É uma ferramenta de geração; instale `wordfreq` e extraia os XMLs antes de executá-la. A lista publicada é uma seleção normalizada, não uma cópia integral de nenhum dos conjuntos de dados. O JSON contém somente a lista de palavras, sem metadados.

```bash
python3 src/scripts/generate-hangman-wordlist.py /caminho/para/xmls \
  src/backend/src/main/resources/data/hangman-words.json
```

O Dicionário Aberto declara licença [CC BY-SA 2.5 Portugal](https://creativecommons.org/licenses/by-sa/2.5/pt/). O wordfreq declara que seus dados podem ser redistribuídos sob [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/). A atribuição e a licença se aplicam à lista derivada distribuída com o projeto. O wordfreq documenta que sua licença permite redistribuição dos dados com as condições de atribuição e compartilhamento pela mesma licença.

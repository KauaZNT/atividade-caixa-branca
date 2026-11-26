#!/usr/bin/env bash
# Compila e executa os testes contra original/ e contra revisado/.
# Requer JDK 11 ou superior. Uso (a partir da raiz do repositório):  bash testes/executar_testes.sh
# Os resultados ficam em evidencias/. O script termina com sucesso mesmo quando há testes
# falhando no original, porque essas falhas são o que se quer demonstrar.

cd "$(dirname "$0")/.." || exit 1
mkdir -p out evidencias

java -version > evidencias/ambiente.txt 2>&1

for versao in original revisado; do
  echo "=== $versao: compilando ==="
  rm -rf "out/$versao" && mkdir -p "out/$versao"
  javac -encoding UTF-8 -d "out/$versao" \
        "$versao/ProcessadorPedidos.java" testes/TestesProcessadorPedidos.java \
        > "evidencias/compilacao_$versao.txt" 2>&1
  echo "compilação terminou com código $? (0 = sem erros)"

  echo "=== $versao: executando testes ==="
  java -cp "out/$versao" TestesProcessadorPedidos       > "evidencias/saida_$versao.txt"      2>&1
  echo "testes terminaram com código $? (0 = todos passaram, 1 = há falhas)"
  java -cp "out/$versao" TestesProcessadorPedidos --tsv > "evidencias/resultados_$versao.tsv" 2>&1
  tail -n 1 "evidencias/saida_$versao.txt"
done

echo "=== original: verificação do ramo inalcançável (linha 37) ==="
javac -encoding UTF-8 -d out/original original/ProcessadorPedidos.java testes/VerificaInviabilidade.java
java -cp out/original VerificaInviabilidade | tee evidencias/inviabilidade_original.txt

exit 0

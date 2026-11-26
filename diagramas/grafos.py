#!/usr/bin/env python3
"""
Fonte dos dois grafos de fluxo de controle do código ORIGINAL (cenário 3).

Esta é a fonte única dos grafos: daqui saem os arquivos .dot, as imagens .png e a conferência
de N, E, P, V(G), decisões, regiões e caminhos básicos. Se o desenho mudar, rode de novo:

    python3 grafos.py            (precisa de Python 3, networkx, numpy e Graphviz 'dot')

Convenções (detalhadas no README):
  - cada nó é um bloco de comandos sequenciais ou uma decisão; break e return entram na topologia;
  - condição composta (vip && subtotal > 100) vira um nó por condição (curto-circuito);
  - switch de n saídas conta como n-1 decisões binárias;
  - arestas excepcionais modeladas: apenas as que chegam ao catch de processar();
  - exceções sem catch no próprio método (ex.: switch(null) em calcularAcrescimo) saem do método
    e não entram no grafo dele.
"""
import subprocess
from pathlib import Path

import networkx as nx
import numpy as np

AQUI = Path(__file__).resolve().parent

# nó: (texto, linhas, tipo)   tipo: seq | dec | exc (chamada/uso que pode lançar exceção) | fim
# aresta: (origem, destino, rótulo, tipo)   tipo: n (normal) | e (excepcional) | x (inalcançável)
GRAFOS = {
    "calcularAcrescimo": {
        "titulo": "Grafo de fluxo de controle - calcularAcrescimo (original, linhas 6 a 23)",
        "entrada": 1,
        "saida": 9,
        "nos": {
            1: ("double acrescimo = 0;", "L7", "seq"),
            2: ("switch (pagamento)", "L8", "dec"),
            3: ('case "PIX":\nacrescimo = 0; break;', "L9-11", "seq"),
            4: ('case "CREDITO":\nif (parcelas > 1)', "L12-13", "dec"),
            5: ("acrescimo = subtotal * 0.08;", "L14", "seq"),
            6: ("acrescimo = subtotal * 0.03;", "L16", "seq"),
            7: ("break;", "L18", "seq"),
            8: ("default:\nacrescimo = 0;", "L19-20", "seq"),
            9: ("return acrescimo;", "L22", "fim"),
        },
        "arestas": [
            (1, 2, "", "n"),
            (2, 3, '"PIX"', "n"),
            (2, 4, '"CREDITO"', "n"),
            (2, 8, "default", "n"),
            (3, 9, "break", "n"),
            (4, 5, "V (parcelas > 1)", "n"),
            (4, 6, "F", "n"),
            (5, 7, "", "n"),
            (6, 7, "", "n"),
            (7, 9, "break", "n"),
            (8, 9, "fim do switch", "n"),
        ],
        "caminhos": {
            "A1": [1, 2, 3, 9],
            "A2": [1, 2, 4, 5, 7, 9],
            "A3": [1, 2, 4, 6, 7, 9],
            "A4": [1, 2, 8, 9],
        },
        "esperado": {"N": 9, "E": 11, "V": 4, "D": 3, "regioes": 4},
    },
    "processar": {
        "titulo": "Grafo de fluxo de controle - processar (original, linhas 25 a 45)",
        "entrada": 1,
        "saida": 14,
        "nos": {
            1: ("subtotal = 0;\ntry {", "L26-27", "seq"),
            2: ("i = 0", "L28", "seq"),
            3: ("i < precos.length", "L28", "dec_exc"),
            4: ("precos[i] >= 0", "L29", "dec"),
            5: ("subtotal += precos[i];", "L30", "seq"),
            6: ("i++", "L28", "seq"),
            7: ("vip", "L33", "dec"),
            8: ("subtotal > 100", "L33", "dec"),
            9: ("subtotal = subtotal * 0.90;", "L34", "seq"),
            10: ("total = subtotal +\ncalcularAcrescimo(...)", "L36", "exc"),
            11: ("total >= 0", "L37", "dec"),
            12: ("ultimoTotal = total;\naprovado = true;", "L38-39", "seq"),
            13: ("catch (RuntimeException e)\n{ /* vazio */ }", "L41-43", "seq"),
            14: ("return aprovado;", "L44", "fim"),
        },
        "arestas": [
            (1, 2, "", "n"),
            (2, 3, "", "n"),
            (3, 4, "V", "n"),
            (3, 7, "F (fim do laço)", "n"),
            (4, 5, "V", "n"),
            (4, 6, "F", "n"),
            (5, 6, "", "n"),
            (6, 3, "volta ao laço", "n"),
            (7, 8, "V", "n"),
            (7, 10, "F", "n"),
            (8, 9, "V", "n"),
            (8, 10, "F", "n"),
            (9, 10, "", "n"),
            (10, 11, "", "n"),
            (11, 12, "V", "n"),
            (11, 14, "F (inalcançável)", "x"),
            (12, 14, "", "n"),
            (3, 13, "precos == null: NPE", "e"),
            (10, 13, "RuntimeException\nde calcularAcrescimo", "e"),
            (13, 14, "", "n"),
        ],
        "caminhos": {
            "C1": [1, 2, 3, 7, 10, 11, 12, 14],
            "C2": [1, 2, 3, 4, 6, 3, 7, 10, 11, 12, 14],
            "C3": [1, 2, 3, 4, 5, 6, 3, 7, 10, 11, 12, 14],
            "C4": [1, 2, 3, 4, 5, 6, 3, 7, 8, 10, 11, 12, 14],
            "C5": [1, 2, 3, 4, 5, 6, 3, 7, 8, 9, 10, 11, 12, 14],
            "C6": [1, 2, 3, 4, 5, 6, 3, 7, 10, 11, 14],
            "C7": [1, 2, 3, 13, 14],
            "C8": [1, 2, 3, 7, 10, 13, 14],
        },
        "esperado": {"N": 14, "E": 20, "V": 8, "D": 7, "regioes": 8},
    },
}


def esc(texto):
    return texto.replace("\\", "\\\\").replace('"', '\\"').replace("\n", "\\n")


def gerar_dot(nome, g):
    linhas = [
        "digraph %s {" % nome,
        '  rankdir=TB; nodesep=0.45; ranksep=0.5;',
        '  labelloc=t; fontname="Helvetica"; fontsize=15; label="%s";' % esc(g["titulo"]),
        '  node [shape=ellipse, style=filled, fillcolor="#eef3fb", color="#33415c", '
        'fontname="Helvetica", fontsize=11];',
        '  edge [fontname="Helvetica", fontsize=10, color="#33415c"];',
    ]
    for n, (texto, linhas_src, tipo) in g["nos"].items():
        rotulo = "N%d\\n%s\\n(%s)" % (n, esc(texto), linhas_src)
        extra = ""
        if tipo in ("dec", "dec_exc"):
            extra += ', fillcolor="#fff2cc"'
        if tipo in ("exc", "dec_exc"):
            extra += ', color="#c0392b", penwidth=2'
        if n == g["entrada"]:
            extra += ", penwidth=3"
        if tipo == "fim":
            extra += ", peripheries=2"
        linhas.append('  %d [label="%s"%s];' % (n, rotulo, extra))
    for (u, v, rot, tipo) in g["arestas"]:
        attrs = ['label="%s"' % esc(rot)] if rot else []
        if tipo == "e":
            attrs += ['style=dashed', 'color="#c0392b"', 'fontcolor="#c0392b"']
        elif tipo == "x":
            attrs += ['style=dotted', 'color="#7f8c8d"', 'fontcolor="#7f8c8d"']
        linhas.append("  %d -> %d [%s];" % (u, v, ", ".join(attrs)))
    legenda = ("Legenda: nó amarelo = decisão; borda vermelha = ponto que pode lançar exceção; "
               "tracejado vermelho = aresta excepcional; pontilhado cinza = aresta inalcançável; "
               "borda dupla = saída.")
    linhas.append('  legenda [shape=plaintext, style="", fontsize=10, label="%s"];' % esc(legenda))
    linhas.append("  %d -> legenda [style=invis];" % g["saida"])
    linhas.append("}")
    return "\n".join(linhas) + "\n"


def analisar(nome, g):
    arestas = [(u, v) for (u, v, _, _) in g["arestas"]]
    G = nx.DiGraph()
    G.add_nodes_from(g["nos"])
    G.add_edges_from(arestas)
    N, E = G.number_of_nodes(), G.number_of_edges()
    P = nx.number_weakly_connected_components(G)
    V = E - N + 2 * P
    D = sum(max(G.out_degree(n) - 1, 0) for n in G.nodes)
    saidas = [n for n in G.nodes if G.out_degree(n) == 0]

    planar, emb = nx.check_planarity(G.to_undirected())
    visitadas, faces = set(), []
    if planar:
        for (a, b) in emb.edges():
            if (a, b) not in visitadas:
                faces.append(emb.traverse_face(a, b, mark_half_edges=visitadas))

    print("=" * 70)
    print(nome)
    print("=" * 70)
    print("N (nós)                 =", N)
    print("E (arestas)             =", E)
    print("P (componentes)         =", P)
    print("V(G) = E - N + 2P       = %d - %d + 2*%d = %d" % (E, N, P, V))
    print("Decisões D (n-1 por nó) =", D, "-> V(G) = D + 1 =", D + 1)
    print("Nó(s) de saída          =", saidas, "(deve haver um só)")
    print("Grafo planar            =", planar)
    print("Regiões (faces)         =", len(faces), "(R = E - N + 2 = %d)" % (E - N + 2))

    conj = set(arestas)
    cobertas, vetores = set(), []
    print("\nCaminhos básicos (cada um deve acrescentar ao menos uma aresta nova):")
    for cid, caminho in g["caminhos"].items():
        pares = list(zip(caminho[:-1], caminho[1:]))
        assert caminho[0] == g["entrada"] and caminho[-1] == g["saida"], cid
        assert all(p in conj for p in pares), "caminho %s usa aresta inexistente" % cid
        novas = [p for p in dict.fromkeys(pares) if p not in cobertas]
        assert novas, "caminho %s não acrescenta aresta nova" % cid
        cobertas.update(pares)
        vec = [pares.count(a) for a in arestas]
        vetores.append(vec)
        print("  %s: %s | arestas novas: %s" % (cid, "-".join(map(str, caminho)),
                                                 ", ".join("%d->%d" % p for p in novas)))
    rank = int(np.linalg.matrix_rank(np.array(vetores)))
    print("\nPosto (rank) da matriz de caminhos =", rank, "| nº de caminhos =", len(vetores))
    print("Arestas não cobertas pelo conjunto =", sorted(conj - cobertas) or "nenhuma")

    esp = g["esperado"]
    assert (N, E, V, D, len(faces)) == (esp["N"], esp["E"], esp["V"], esp["D"], esp["regioes"]), \
        "valores divergem do esperado"
    assert V == D + 1 == len(faces) == rank == len(vetores) and P == 1 and len(saidas) == 1
    print("CONFERÊNCIA OK: V(G) = D + 1 = regiões = posto = nº de caminhos =", V)
    if faces:
        print("\nFaces (nós que formam cada região; a maior é a região externa):")
        for i, f in enumerate(sorted(faces, key=lambda x: (len(x), x)), 1):
            print("  face %d: %s" % (i, f))
    print()


def main():
    for nome, g in GRAFOS.items():
        (AQUI / ("%s.dot" % nome)).write_text(gerar_dot(nome, g), encoding="utf-8")
        subprocess.run(["dot", "-Tpng", "-Gdpi=130", str(AQUI / ("%s.dot" % nome)),
                        "-o", str(AQUI / ("%s.png" % nome))], check=True)
        analisar(nome, g)


if __name__ == "__main__":
    main()

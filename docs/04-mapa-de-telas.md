# 04 — Mapa de telas

> Atualizado em 23/12/2026, com o novo layout.

## Entrada

```text
Boas-vindas (4 páginas) → Escolher perfil
├── Sou idoso → Código de 8 letras e números → Início do idoso
├── Sou responsável → E-mail ou Google → Início do responsável
├── Sou cuidador → E-mail ou Google → Início do cuidador
└── Criar uma conta
```

## Idoso

"Preciso de ajuda" fica fixo no rodapé de Início, Lembretes, Contatos, Onde estou, Aprender e Jogos.

```text
Início (próximo lembrete em destaque)
├── Lembretes → Novo / Editar / Excluir
├── Ligar → Novo contato
├── Aprender → Lição passo a passo
├── Jogos → 5 jogos e placar
├── Onde estou → mostrar ou não a posição
├── Ajustes → Perfil, Contatos, Localização
└── Preciso de ajuda → Confirmar → Pedido enviado
```

## Responsável e cuidador (abas)

| Aba | Responsável | Cuidador |
|---|---|---|
| 1 | Início | Início |
| 2 | Agenda | Agenda |
| 3 | Mapa | Mapa |
| 4 | Contatos | Contatos |
| 5 | Acessos | Guia |

O responsável abre a ficha de saúde e o guia pelo Início. O cuidador abre a Emergência pelo Início.

## Telas cheias

| Tela | Arquivo |
|---|---|
| Alarme do lembrete | `alarm/AlarmeDisparoActivity.kt` |
| Alarme de emergência | `alarm/AlarmeDisparoEmergenciaActivity.kt` |

## Onde fica cada coisa

- `ui/theme`: paleta por função, alto contraste, fonte e tamanho de letra;
- `ui/components`: botões, campos, linhas, avisos, barras e painéis;
- `ui/screens`: uma tela por arquivo, com o desenho (`...Conteudo`) separado do acesso a dados;
- `app/src/test/.../ImagensDasTelasTest.kt`: desenha as telas e confere cortes.

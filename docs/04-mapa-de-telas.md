# 04 — Mapa de telas

> Atualizado em 24/12/2026.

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
├── Falar → comando de voz
├── Aprender → Lição passo a passo / Recebi algo estranho
├── Jogos → 6 jogos e placar
├── Onde estou → mostrar ou não a posição
├── Ajustes → Perfil, Contatos, Localização, Documentos, Perceber quedas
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

O responsável abre pelo Início a ficha de saúde, os documentos, os esquecimentos, "O que pode usar" e o guia. O cuidador abre pelo Início a Emergência, os documentos e os esquecimentos. O histórico fica na Agenda.

## Telas cheias

| Tela | Arquivo |
|---|---|
| Alarme do lembrete | `alarm/AlarmeDisparoActivity.kt` |
| Alarme de emergência | `alarm/AlarmeDisparoEmergenciaActivity.kt` |
| Você está bem? (queda) | `alarm/QuedaActivity.kt` |

## Onde fica cada coisa

- `ui/theme`: paleta por função, alto contraste, fonte e tamanho de letra;
- `ui/components`: botões, campos, linhas, avisos, barras e painéis;
- `ui/screens`: uma tela por arquivo, com o desenho (`...Conteudo`) separado do acesso a dados;
- `app/src/test/.../ImagensDasTelasTest.kt`: desenha as telas e confere cortes.

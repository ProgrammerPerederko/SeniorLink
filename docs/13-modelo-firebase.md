# 13 — Modelo do Firebase

> Contrato atual do Firebase usado pelo código do SeniorLink. Atualizado em 02/12/2026.

## 1. Serviços utilizados

### Firebase Authentication

| Perfil | Forma de login |
|---|---|
| Responsável | e-mail e senha ou Google |
| Cuidador | e-mail e senha ou Google |
| Idoso | **anônimo**, criado automaticamente no aparelho do idoso |

O idoso não precisa de e-mail nem senha. O aparelho dele recebe uma sessão anônima do Firebase e passa a ter um `auth.uid` real. A sessão permanece até o idoso sair da conta.

> O provedor **Anônimo** precisa estar habilitado em *Authentication → Sign-in method*.

### Firebase Realtime Database

Backend operacional do aplicativo. As regras estão versionadas em [`database.rules.json`](../database.rules.json).

## 2. Modelo de acesso

Quem pode ver e alterar os dados de um idoso é definido em um único lugar:

```text
usuarios/{idosoId}/membros/{uid}
├── papel     # idoso | responsavel | cuidador
├── nome      # nome ou e-mail da conta, só para exibição
├── codigo    # código usado para entrar (quando houver)
└── desde
```

Cada conta mantém um índice dos idosos que acompanha:

```text
vinculos/{uid}/{idosoId} = "responsavel" | "cuidador" | "idoso"
```

### Como alguém se torna membro

1. Um membro **idoso** ou **responsável** gera um código em `codigos_acesso/{codigo}`.
2. A outra pessoa digita o código no app.
3. O app grava `usuarios/{idosoId}/membros/{uid}` com o mesmo código. As regras só aceitam se o código existir, apontar para aquele idoso, tiver o mesmo papel e tiver menos de 48 horas.
4. O app grava `vinculos/{uid}/{idosoId}` e apaga o código.

```text
codigos_acesso/{codigo}
├── idosoId
├── papel       # papel que quem usar o código vai receber
├── criadoPor
└── criadoEm
```

Os códigos têm 8 caracteres de `ABCDEFGHJKMNPQRSTUVWXYZ23456789` (sem 0/O e 1/I/L), o que dá cerca de 8,5 × 10¹¹ combinações. Não é possível listar `codigos_acesso`, só ler um código específico.

### Fluxos

| Situação | O que acontece |
|---|---|
| Responsável adiciona um idoso | cria `usuarios/{idosoId}` com ele mesmo como membro `responsavel` e gera um código `idoso` para o celular do idoso |
| Idoso se cadastra sozinho | o aparelho entra de forma anônima, cria o registro como membro `idoso` e mostra um código `responsavel` para passar adiante |
| Cuidador | cria conta com e-mail e digita um código `cuidador` gerado pelo responsável |
| Celular novo do idoso | o responsável gera um novo código `idoso` |
| Remover acesso | o responsável toca em "Remover" na lista de acessos; o app da pessoa removida apaga o próprio vínculo ao perder a permissão, e o celular do idoso volta ao login |

## 3. Perfil do idoso

```text
usuarios/
└── {idosoId}/
    ├── nome
    ├── tipo               # sempre "idoso"
    ├── cadastroCompleto
    ├── emailResponsavel   # informativo; não é usado para autorização
    ├── criadoEm
    ├── idade
    ├── tipoSanguineo
    ├── condicoesMedicas
    ├── alergias
    ├── medicamentos
    ├── endereco
    ├── telefone
    ├── membros/
    ├── lembretes/
    └── contatos/
```

O PIN foi removido do modelo.

## 4. Localização

```text
localizacoes/{idosoId}/
├── latitude
├── longitude
├── precisao
└── timestamp   # ServerValue.TIMESTAMP
```

Somente o aparelho do idoso publica a posição. Responsável e cuidador apenas leem.

## 5. Emergência

Fonte única:

```text
emergencias/{idosoId}/
├── ativo
├── idosoId
├── nomeIdoso
├── latitude      # ausente até o GPS responder (nunca 0,0)
├── longitude
├── acionadoPor
├── timestamp
├── encerradoPor
└── encerradoEm
```

O antigo espelho `usuarios/{idosoId}/emergencia_ativa` e o campo `alertaAtivo` foram removidos.

Enquanto o alerta está ativo, o aparelho do idoso atualiza `latitude` e `longitude` a cada leitura do GPS.

## 6. Lembretes

```text
usuarios/{idosoId}/lembretes/{lembreteId}/
├── titulo
├── horario       # HH:mm, repete todos os dias
├── categoria
├── concluido
└── concluidoEm   # yyyy-MM-dd
```

O lembrete é diário. O app só o considera concluído se `concluidoEm` for o dia atual, então ele volta a aparecer como pendente no dia seguinte.

O aparelho do idoso agenda os alarmes sempre que a lista muda e os reagenda depois que o celular reinicia.

## 7. Contatos

```text
usuarios/{idosoId}/contatos/{contatoId}/
├── nome
├── parentesco
└── telefone
```

## 8. Ranking

```text
ranking_idosos/{uid}/
├── nome
├── avatar
└── pontos
```

Qualquer usuário autenticado lê; cada um grava somente o próprio registro.

## 9. Arquivos responsáveis

| Arquivo | Papel |
|---|---|
| `data/SeniorLinkRepository.kt` | acesso ao Realtime Database, códigos e vínculos |
| `data/CodigoAcesso.kt` | geração e validação dos códigos |
| `data/Sessao.kt` | papel e idoso selecionado no aparelho |
| `location/LocationRepository.kt` | captura e publicação da localização |
| `services/AlertaBackgroundService.kt` | aviso de emergência com o app fechado |
| `alarm/LembreteAlarmManager.kt` | agendamento diário dos lembretes |
| `database.rules.json` | Security Rules |

## 10. Publicar as regras

```bash
npm install -g firebase-tools
firebase login
firebase use <id-do-projeto>
firebase deploy --only database
```

## 11. Testes das regras

Os testes ficam em [`firebase-tests/`](../firebase-tests) e rodam no CI a cada push:

```bash
cd firebase-tests
npm install
npm test   # sobe o emulador do Realtime Database e roda os testes
```

É preciso ter Node.js 20+ e Java 21 instalados.

## 12. Pendências

- política de retenção da localização e do histórico de emergências.

## Campos adicionados em 23/12/2026

```text
usuarios/{idosoId}/lembretes/{lembreteId}/
├── repeticao        # todo_dia | alguns_dias | uma_vez (ausente = todo_dia)
├── dias             # "2,4,6", com 1 = domingo; só em alguns_dias
├── data             # yyyy-MM-dd; só em uma_vez
├── falar            # ler em voz alta ao tocar
├── concluidoPor     # quem marcou como feito
└── concluidoHora    # HH:mm

emergencias/{idosoId}/atendentes/{uid}/
├── nome
└── em
```

Cada conta só grava a si mesma em `atendentes`. "Estou atendendo" não encerra o alerta: só "Encerrar" ou o próprio idoso fazem isso.

Quando o idoso desliga "Mostrar para quem me acompanha", `localizacoes/{idosoId}` é apagado. O pedido de ajuda continua enviando a posição.

## Campos das melhorias de rotina

```text
usuarios/{idosoId}/esquecimentos/{id}/   # automático: {lembreteId}_{yyyy-MM-dd}
├── tipo, texto, em, por
└── automatico
usuarios/{idosoId}/area/
├── latitude, longitude
└── raio                                 # metros
usuarios/{idosoId}/lembretes/{id}/alteradoEm
```

## Campos adicionados em 24/12/2026

```text
usuarios/{idosoId}/controles/
├── jogos, editarContatos, editarLembretes   # ausente = liberado
usuarios/{idosoId}/historico/{yyyy-MM-dd}/{lembreteId}/
├── titulo, horario, hora, por
documentos/{idosoId}/{documentoId}/
├── nome, tipo, em, por
└── paginas                                  # 1 a 10
documentos_paginas/{idosoId}/{documentoId}/p0…p9   # JPEG em base64, até 900.000 caracteres
emergencias/{idosoId}/motivo                 # "queda" ou ausente
```

`documentos` e `documentos_paginas` ficam fora de `usuarios` para que abrir o perfil não baixe as imagens. Publique as regras antes de usar.

## Apagar um idoso

Só um membro `responsavel` pode apagar `usuarios/{idosoId}`. O app remove na mesma gravação `documentos`, `documentos_paginas`, `localizacoes`, `emergencias` e o próprio vínculo. Os vínculos das outras contas são apagados pelos aparelhos delas ao perderem o acesso.

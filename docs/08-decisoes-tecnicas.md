# 08 — Decisões técnicas

## ADR-001 — Evolução incremental

**Decisão:** manter a base atual e evoluir por etapas.

## ADR-002 — Documentação versionada

**Decisão:** manter a documentação técnica e de produto em `docs/`.

## ADR-003 — Realtime Database como backend atual

**Decisão:** utilizar Firebase Authentication + Firebase Realtime Database.

**Motivo:** os fluxos de localização, lembretes, contatos e emergência já utilizam o Realtime Database.

**Resultado:** a persistência do perfil foi alinhada ao mesmo banco e a dependência do Cloud Firestore foi removida.

## ADR-004 — Segurança por camadas

**Decisão:** localização, dados médicos, contatos e emergência são dados sensíveis.

A UI nunca deve ser tratada como autorização.

## ADR-005 — Segredos fora do código

**Decisão:** a chave real do Maps fica somente em `secrets.properties`.

**Pendência:** a chave anteriormente exposta no histórico precisa ser revogada/rotacionada.

## ADR-006 — UI não é autorização

A seleção de perfil e as rotas da `MainActivity` controlam experiência, não segurança.

A autorização definitiva deverá ficar no backend.

## ADR-007 — UID para identidade autenticada

Quando houver Firebase Authentication, o UID é a identidade remota preferencial.

A localização autenticada usa `localizacoes/{auth.uid}`.

## ADR-008 — Debug separado de produção

`idoso_teste`, diagnóstico detalhado e logs de coordenadas detalhados são restritos ao debug.

## ADR-009 — Preferências locais

A fonte, o alto contraste e a leitura de voz são preferências locais e agora são persistidas em SharedPreferences.

## ADR-010 — Dono explícito dos alarmes

O agendamento do lembrete leva o `idosoId` junto ao PendingIntent.

**Motivo:** a tela de alarme precisa saber qual registro remoto deve ser atualizado quando o usuário concluir o lembrete.

## ADR-011 — Evitar listeners duplicados no serviço

`AlertaBackgroundService` não deve registrar o mesmo conjunto de listeners novamente quando `onStartCommand` for chamado mais de uma vez.

## ADR-012 — Queda confirma antes de avisar

**Decisão:** o sensor só abre a pergunta "Você está bem?". O alerta sai após 45 segundos sem resposta.

**Motivo:** o acelerômetro do celular erra nos dois sentidos. O recurso começa desligado porque gasta bateria.

## ADR-013 — Voz sem IA paga

**Decisão:** reconhecimento de voz do Android e interpretação por palavras no aparelho. O pedido de ajuda por voz ainda exige confirmação na tela.

## ADR-014 — Documentos no Realtime Database

**Decisão:** guardar páginas como JPEG de até cerca de 450 KB, separadas dos dados da lista.

**Motivo:** o Firebase Storage exige plano com cobrança. O plano gratuito tem limite de espaço e tráfego: com muitos usuários, migrar para o Storage.

## ADR-015 — Controles são de interface

**Decisão:** os controles do responsável escondem opções no app do idoso, mas não mudam as permissões do banco. O pedido de ajuda fica sempre liberado.

## Pendências arquiteturais

- Security Rules por UID;
- vínculo Responsável ↔ Idoso;
- autorização de Cuidador;
- autenticação segura do Idoso;
- remoção do PIN;
- remoção de `idoso_teste`;
- retenção da localização;
- auditoria de acesso.

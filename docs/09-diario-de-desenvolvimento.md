# 09 — Diário de desenvolvimento

## 07/10/2026 — Documentação incorporada ao projeto

A documentação foi criada dentro do repositório para acompanhar o desenvolvimento.

## 15/11/2026 — Revisão de segurança

Foram aplicadas correções relacionadas a segredos, PIN local, backup, logs e identificação por UID na localização.

## 15/11/2026 — Revisão geral de código

### Banco e perfil

- perfil do Idoso alinhado ao Firebase Realtime Database;
- remoção da dependência do Cloud Firestore;
- preferências de acessibilidade passaram a ser persistidas localmente;
- documentação do modelo do Firebase consolidada em `docs/13-modelo-firebase.md`.

### Localização

- Home deixou de escrever no caminho antigo `usuarios/{id}/localizacao`;
- `LocationRepository` passou a ser a fonte de gravação;
- caminho padronizado em `localizacoes/{id}`;
- debug pode usar `id_idoso` antes da migração definitiva do Idoso para Authentication.

### Lembretes

- `idosoId` passou a acompanhar o PendingIntent do lembrete;
- a tela do alarme consegue concluir o registro correto;
- o fluxo de cinco minutos de adiamento permanece local.

### Serviço de emergência

- `AlertaBackgroundService` passou a evitar registro duplicado de listeners em chamadas repetidas de `onStartCommand`;
- listeners são removidos e a coleção interna é limpa no encerramento.

### Documentação

Foram atualizados:

- README;
- estado atual;
- arquitetura;
- mapa de telas;
- requisitos;
- roadmap;
- plano de testes;
- decisões técnicas;
- backlog;
- auditoria;
- modelo Firebase;
- guia de commits.

### Pendências

- Security Rules;
- vínculo por UID;
- autenticação definitiva do Idoso;
- remoção do PIN remoto;
- rotação da chave exposta do Maps;
- testes de acesso cruzado;
- política de retenção de localização.

## 02/12/2026 — Novo modelo de acesso e correções funcionais

### Segurança

- login do idoso por PIN substituído por autenticação anônima e código de acesso de uso único;
- Security Rules versionadas (`database.rules.json` e `firebase.json`);
- vínculos por UID em `usuarios/{idosoId}/membros` e `vinculos/{uid}`;
- serviço de emergência deixou de ler o nó `usuarios` inteiro.

### Correções

- emergência gravada em um único lugar, sem coordenadas 0,0 e com o estado lido do banco ao reabrir a tela;
- aviso de emergência com o app fechado via notificação de tela cheia (Android 10+), também para o cuidador;
- responsável e cuidador reabrem o app na própria área (o perfil fica salvo);
- cuidador vincula e escolhe o idoso que acompanha, e agenda, localização e emergência usam esse idoso;
- lembretes repetem todos os dias, voltam a ficar pendentes no dia seguinte, sobrevivem à reinicialização do celular e a soneca não altera mais o horário original;
- tela "Novo lembrete" sem funcionamento e rotas mortas removidas.

### Limpeza

- `FirestoreRepository` renomeado para `SeniorLinkRepository`;
- telas de onboarding em XML, layouts e dependências sem uso removidos;
- `AlertaBackgroundService` movido para a pasta `services`;
- testes unitários para códigos de acesso, navegação inicial, horário dos lembretes e textos de tempo.

## 02/12/2026 — Gestão de acessos, ViewModels e testes das regras

- painel do responsável mostra quem tem acesso ao idoso e permite remover cuidadores e celulares;
- o celular do idoso removido mostra um aviso, cancela os alarmes e volta ao login;
- ViewModels para painel do responsável, área do cuidador, lembretes e emergência;
- `FeatureScreens.kt`, `ManagementScreens.kt`, `ResponsavelScreens.kt` e `JogosScreen.kt` divididos em um arquivo por tela;
- 36 testes das Security Rules no Firebase Emulator, rodando no CI.

## 23/12/2026 — Novo layout

- telas dos três perfis refeitas com paleta, fonte e componentes comuns;
- alto contraste e tamanho de letra passam a valer no aplicativo inteiro;
- lembretes com edição, dias da semana, uma vez só, voz e registro de quem fez;
- endereço por extenso pelo serviço do Android e aviso de posição antiga;
- "Estou atendendo" avisa o idoso sem encerrar o alerta;
- correção: o alarme sem resposta por 3 minutos era marcado como feito; agora continua pendente;
- correção: dois lembretes no mesmo horário aparecem um depois do outro;
- correção: o pedido de ajuda só diz "enviado" depois da confirmação do servidor;
- o placar deixou de misturar jogadores fictícios;
- testes desenham as telas e acusam texto cortado, inclusive em 360 dp com letra extra.

Pendente: teste em aparelho físico.

## 23/12/2026 — Melhorias de segurança e rotina

- issues tratadas: #10, #18, #22, #23, #25, #27 e #28;
- o app do idoso passa a funcionar em segundo plano;
- o alarme de emergência não para mais sozinho depois de 1 minuto;
- pendente: teste em aparelho físico de alarme, esquecimento, área e ficha bloqueada.

## 24/12/2026 — Itens restantes do quadro

- issues tratadas: #8, #11, #13, #17, #24, #29, #30 e #31; #21 em parte, sem IA;
- queda, voz, paciência, documentos, golpes, controles, histórico e guia com progresso;
- regras novas para documentos: é preciso publicar `database.rules.json`;
- pendente: teste em aparelho físico, principalmente da percepção de quedas.

## 24/12/2026 — Mapa, jogos, ficha e animações

- mapa: o ponto pulava porque duas partes do app enviavam posições com precisões diferentes; uma posição antiga também era publicada como atual;
- jogos: mais conteúdo, rodadas com resultado, níveis, dicas e cartas maiores na paciência;
- ficha: opções para selecionar, botão de salvar fixo e tela de consulta separada da edição;
- mensagens mais claras quando o acesso do idoso falha;
- pendente: conferir o mapa em aparelho físico.

## 24/12/2026 — Demora no cadastro do idoso

- quem acabou de ser cadastrado aparece na hora; antes, surgia "nenhum idoso" até o servidor responder;
- a lista recomeça ao trocar de conta no mesmo aparelho;
- cadastro e código fazem menos idas ao servidor e avisam quando não há conexão, em vez de girar sem fim;
- um erro passageiro não apaga mais o vínculo: só a falta de permissão.

## 24/12/2026 — Apagar um cadastro

- em Acessos, o responsável apaga um idoso cadastrado errado, digitando o nome para confirmar;
- some tudo em uma gravação só; cuidador e idoso não podem apagar;
- regras novas: é preciso publicar `database.rules.json`.

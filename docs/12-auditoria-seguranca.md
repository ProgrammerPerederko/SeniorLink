# 12 — Auditoria de segurança

> Revisão inicial em 15/11/2026. Atualizada em 02/12/2026 com o novo modelo de acesso.

## Resultado

O SeniorLink possui uma camada funcional de Authentication, Realtime Database, localização, lembretes e emergência, mas ainda não deve ser considerado pronto para produção.

Esta auditoria registra tanto correções já aplicadas quanto riscos que dependem do backend Firebase.

## Correções aplicadas

### Segredos

- `local.defaults.properties` não contém mais uma chave real do Maps;
- `secrets.properties` permanece local;
- `.gitignore` cobre credenciais e certificados;
- a chave que foi encontrada no histórico foi removida das referências de branch do repositório;
- o valor real não é mantido no estado atual do repositório;
- a chave antiga exposta foi excluída no Google Cloud;

### Perfil e banco

- perfil do Idoso alinhado ao Realtime Database;
- dependência do Cloud Firestore removida;
- persistência remota usa `usuarios/{idosoId}`;
- preferências locais são persistidas em SharedPreferences.

### PIN

- o PIN não é salvo em SharedPreferences;
- o PIN ainda existe no Realtime Database;
- o login do Idoso ainda consulta esse PIN;
- essa estratégia é temporária e não representa autenticação de produção.

### Localização

- produção usa `localizacoes/{auth.uid}` quando há Authentication;
- debug pode usar `id_idoso` local;
- `idoso_teste` permanece somente como fallback de debug;
- Home e tela de localização utilizam o mesmo repositório;
- logs de coordenadas detalhados ficam restritos ao debug.

### Lembretes

- o `idosoId` acompanha o alarme;
- a conclusão do alarme pode atualizar o lembrete do idoso correto.

### Serviço de emergência

- listeners são removidos em `onDestroy`;
- chamadas repetidas de `onStartCommand` não registram novamente o mesmo monitoramento.

### Backup

- SharedPreferences foi excluído do backup automático.

## Correções de 02/12/2026

### Autenticação do idoso

- o PIN de 4 dígitos foi removido do app e do banco;
- o aparelho do idoso usa autenticação anônima do Firebase, então toda gravação tem `auth.uid`;
- o acesso de um novo aparelho ou pessoa usa um código de uso único de 8 caracteres, válido por 48 horas.

### Autorização

- as Security Rules estão versionadas em `database.rules.json`;
- leitura e escrita dos dados de um idoso exigem que `auth.uid` esteja em `usuarios/{idosoId}/membros`;
- o vínculo por e-mail (`emailResponsavel`) deixou de ser usado para autorização;
- o serviço de emergência não lê mais o nó `usuarios` inteiro: usa `vinculos/{uid}`;
- `idoso_teste` e o nó `diagnostico` foram removidos;
- a tela principal deixou de aparecer por cima da tela bloqueada.

### Emergência

- há uma fonte única, `emergencias/{idosoId}`, sem gravações duplicadas e sem coordenadas 0,0;
- o aviso com o app fechado usa notificação de tela cheia, compatível com o Android 10+.

## Documentos de saúde (24/12/2026)

- só membros do idoso leem ou gravam `documentos` e `documentos_paginas`; há testes de acesso cruzado;
- as páginas não têm criptografia própria: quem administra o projeto Firebase consegue abri-las;
- fotos temporárias ficam na área privada do app e são apagadas depois da leitura;
- os controles do responsável são de interface, não de autorização.

## Riscos ainda existentes

1. A retenção de localização e do histórico de emergências não está definida.
2. Dados criados no modelo antigo (com PIN e sem `membros`) ficam inacessíveis e devem ser apagados ou migrados.

Resolvidos em 02/12/2026: as regras têm 36 testes no Firebase Emulator (job no CI), incluindo acesso cruzado entre contas, e o responsável pode remover o acesso de cuidadores e de celulares do idoso.

## Critério para produção

O SeniorLink pode ir para testes com usuários reais quando:

- as regras de `database.rules.json` estiverem publicadas;
- o provedor Anônimo estiver habilitado no Firebase Authentication;
- a retenção de localização estiver definida.

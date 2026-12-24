# 06 — Roadmap

## Fase 0 — Base

- [x] Projeto Android abre no Android Studio
- [x] Gradle sincroniza
- [x] Home e telas principais
- [x] Documentação versionada
- [ ] Android CI concluir build e testes no GitHub Actions
- [ ] Gerar APK de debug como artefato do CI

## Fase 1 — Interfaces

- [x] Login
- [x] Cadastro
- [x] Onboarding Compose
- [x] Contatos
- [x] Configurações
- [x] Treinamento
- [x] Fluxos de Idoso, Responsável e Cuidador

## Fase 2 — Integrações

- [x] Firebase Authentication por e-mail/senha
- [x] Recuperação de senha
- [x] Login com Google
- [x] Firebase Realtime Database
- [x] GPS
- [x] Google Maps
- [x] Lembretes e alarmes locais
- [x] Emergência em tempo real
- [x] Localização padronizada em localizacoes/{id}
- [x] Perfil migrado para Realtime Database
- [x] Alarmes associados ao idosoId

## Fase 3 — Segurança

- [x] Segredo do Maps fora de local.defaults.properties
- [x] .gitignore reforçado
- [x] PIN não é salvo em SharedPreferences
- [x] SharedPreferences excluído de backup
- [x] Logs detalhados de coordenadas limitados ao debug
- [x] Escrita com UID autenticado na localização
- [ ] Rotacionar chave do Maps exposta no histórico
- [ ] Definir Security Rules
- [ ] Vínculo Responsável → Idoso por UID
- [ ] Vínculo Cuidador → Idoso por UID
- [ ] Autenticação definitiva do Idoso
- [x] Remover PIN remoto
- [ ] Remover idoso_teste
- [ ] Testar acesso cruzado

## Fase 4 — Qualidade

- [ ] Testes unitários de regras de negócio
- [ ] Testes instrumentados
- [ ] Testes no aparelho físico
- [ ] Testes offline/online
- [ ] Testes de permissões
- [ ] Testes de lembretes
- [ ] Testes de emergência
- [ ] Testes de localização
- [ ] Testes de acessibilidade
- [ ] Validação do APK produzido pelo CI

## Fase 5 — Entrega

- [ ] Manual do idoso
- [ ] Manual do responsável
- [ ] Manual do cuidador
- [ ] Manual técnico
- [ ] APK de demonstração
- [ ] Checklist final
- [ ] Preparação para loja

## Depende de decisão

- [ ] #20 e #33: teste grátis e planos (preço, prazo e Google Play Billing)
- [ ] #21: assistente com IA (custo por uso e servidor próprio)
- [ ] #32: tag física (qual aparelho usar)
- [ ] #34: solução de diabetes (parceiro e dados que podem ser usados)

## Critério de avanço

Uma fase só avança quando os itens críticos da fase anterior estiverem validados e documentados.

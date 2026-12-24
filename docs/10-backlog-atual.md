# 10 — Backlog atual

> Revisado em 24/12/2026. A ordem abaixo considera primeiro o que impede uma entrega confiável e segura.

## P0 — bloqueadores de estabilidade e entrega

- [x] Fazer o Android CI concluir assembleDebug no GitHub Actions
- [x] Fazer o Android CI concluir test
- [x] Validar o ambiente CI com JDK 17 + AGP 9.3.1 + Gradle 9.6
- [ ] Registrar no PR a evidência de build/teste aprovado
- [ ] Testes automatizados dos fluxos críticos
- [ ] Testes no dispositivo físico dos fluxos de localização e emergência
- [x] Atualizar alarmes no celular do idoso sem precisar abrir o aplicativo
- [x] Enviar a localização com o aplicativo do idoso fechado
- [x] Edição completa de lembretes
- [x] Repetição configurável dos lembretes

## P1 — segurança

- [x] Security Rules do Realtime Database
- [x] Vínculo Responsável → Idoso por UID
- [x] Vínculo Cuidador → Idoso por UID
- [x] Autenticação definitiva do Idoso
- [x] Remover PIN remoto
- [x] Remover idoso_teste
- [x] Testar acesso cruzado
- [ ] Rotacionar chave do Maps exposta no histórico
- [ ] Definir retenção de localização
- [ ] Auditoria de acesso aos dados sensíveis

## P1 — acessibilidade

- [x] Escala de fonte
- [x] Alto contraste
- [x] Persistência das preferências
- [ ] Completar leitura por voz nas funções críticas
- [ ] Teste formal de acessibilidade no aparelho
- [ ] Revisão de tamanhos de toque

## P2 — qualidade técnica

- [x] Testes unitários
- [ ] Testes instrumentados
- [ ] Testes offline/online
- [ ] Testes de permissões
- [ ] Testes de localização
- [ ] Testes de lembretes
- [ ] Testes de emergência
- [x] Testes de acesso cruzado
- [ ] Validar APK de debug gerado pelo CI
- [ ] Criar artefato de APK no pipeline após o build ficar verde

## P3 — produto

- [x] Treinamento avançado do idoso
- [x] Dúvidas do celular e prevenção de golpes
- [x] Documentos e exames
- [x] Histórico de cuidados
- [ ] Validar a percepção de quedas em aparelho físico
- [ ] Decidir planos, IA, tag física e diabetes (ver roadmap)
- [ ] Histórico de localização com retenção definida
- [ ] Logs de segurança
- [ ] Telemetria de erros
- [ ] Publicação em loja

## Regra de prioridade

Segurança crítica → estabilidade do build → qualidade/testes → acessibilidade → funcionalidades novas → refinamento.

## Critério para mover uma tarefa para concluída

Uma tarefa só deve ser marcada como [x] quando houver:

1. implementação no código;
2. validação correspondente;
3. documentação atualizada quando aplicável;
4. evidência no commit/PR.

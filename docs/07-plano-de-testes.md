# 07 — Plano de testes

## 1. Build

Na raiz do projeto:

```powershell
.\gradlew.bat assembleDebug
```

Resultado esperado: APK de debug gerado sem erro de compilação.

## 2. Testes unitários

```powershell
.\gradlew.bat test
```

Executar quando houver alteração em regras de negócio, modelos ou repositórios.

## 3. Testes instrumentados

Quando houver dispositivo/emulador:

```powershell
.\gradlew.bat connectedAndroidTest
```

## 4. Inicialização

Validar:

1. abrir o app;
2. navegar pelo onboarding;
3. entrar no login;
4. abrir a Home;
5. voltar e avançar entre telas.

Resultado esperado: nenhum crash.

## 5. Autenticação

Validar:

- cadastro do responsável;
- login;
- recuperação de senha;
- login com Google;
- logout;
- cadastro/login do cuidador;
- entrada do idoso por código de acesso.

## 6. Perfil

Validar:

- leitura;
- alteração;
- salvamento;
- fechamento;
- reabertura;
- persistência após reiniciar o app.

## 7. Localização

Validar:

- permissão concedida;
- permissão negada;
- GPS indisponível;
- GPS disponível;
- escrita em `localizacoes/{id}`;
- leitura pelo responsável;
- atualização do mapa;
- encerramento do rastreamento.

## 8. Lembretes

Validar:

- criação;
- persistência;
- agendamento;
- abertura na tela bloqueada;
- concluir;
- adiar cinco minutos;
- excluir;
- reiniciar o aplicativo.

Também verificar se o lembrete concluído foi alterado no `idosoId` correto.

## 9. Emergência

Validar:

- confirmação;
- gravação do alerta;
- localização;
- painel do responsável;
- alerta em segundo plano;
- parada do alarme;
- encerramento do estado.

## 10. Contatos

Validar:

- criar;
- listar;
- ligar;
- excluir;
- estado vazio.

## 11. Acessibilidade

Validar:

- fonte normal;
- fonte grande;
- fonte extra;
- alto contraste;
- tamanhos de toque;
- leitura de textos críticos.

## 12. Segurança

Usar duas contas diferentes:

- responsável A não pode acessar dados do idoso B;
- cuidador A não pode acessar dados fora do vínculo;
- alterar manualmente um `idosoId` não deve liberar dados;
- usuário deslogado não deve gravar dados protegidos.

## 13. Roteiro com os três perfis

Use dois ou três celulares. Antes, publique `database.rules.json`. Avise a família: os testes de ajuda tocam de verdade.

| # | Quem | Passo | Esperado |
|---|---|---|---|
| 1 | Responsável | Adicionar idoso e gerar código | Código de 8 caracteres |
| 2 | Idoso | Entrar com o código | Início com o nome certo |
| 3 | Cuidador | Entrar com um código de cuidador | Vê a mesma pessoa |
| 4 | Responsável | Criar lembrete para daqui a 3 minutos, com o app do idoso fechado | Toca no horário no celular do idoso |
| 5 | Idoso | Tocar em "Já fiz" | Responsável vê quem fez, também no Histórico |
| 6 | Idoso | Pedir ajuda e confirmar | Os outros celulares tocam, mesmo com o app fechado |
| 7 | Cuidador | "Estou atendendo" | Idoso vê o nome de quem atende |
| 8 | Idoso | Ligar "Perceber quedas" | Explicação e aviso de que não é equipamento médico |
| 9 | Idoso | Soltar o celular de cerca de 1 metro sobre um colchão e não mexer | Pergunta "Você está bem?"; "Estou bem" cancela |
| 10 | Idoso | Repetir o 9 sem responder | Em 45 segundos os outros recebem "Possível queda" |
| 11 | Idoso | Andar 10 minutos com o celular no bolso | Não deve tocar; anotar se tocar |
| 12 | Idoso | Falar "o que eu tenho hoje" e "ligar para" um contato | Lê os lembretes; abre o telefone com o número |
| 13 | Responsável | Guardar uma foto e um PDF em Documentos | Cuidador e idoso conseguem abrir |
| 14 | Responsável | Desligar jogos, contatos e lembretes em "O que pode usar" | Idoso não vê jogos nem botões de editar; a ajuda continua |
| 15 | Responsável | Remover o cuidador | Cuidador perde o acesso, inclusive aos documentos |
| 16 | Idoso | Reiniciar o celular | Lembretes tocam; localização volta ao abrir o app |
| 17 | Responsável | Abrir o Mapa com o app do idoso fechado e a pessoa andando | Posição muda em alguns minutos, com o horário |
| 18 | Idoso | Abrir e sair de cada jogo, inclusive a paciência | Jogo funciona e "Voltar" retorna à lista |
| 19 | Idoso | Fazer uma lição e responder "Recebi algo estranho" | Passos avançam; a resposta "Sim" avisa que parece golpe |
| 20 | Responsável e cuidador | Ler uma etapa do Guia, fechar e abrir o app | Etapa continua concluída |
| 21 | Todos | Usar o "voltar" do Android em cada tela | Volta uma tela por vez, sem fechar o app de surpresa |
| 22 | Idoso e responsável | Arrastar o mapa e esperar 30 segundos | A tela não rola junto, o mapa não volta sozinho; "Voltar ao ponto" recentraliza |
| 23 | Idoso | Ficar parado 2 minutos com o mapa aberto | O ponto não pula |
| 24 | Idoso | Desligar o GPS e abrir "Onde estou" | Aparece "Ligar o GPS" |
| 25 | Responsável | Abrir uma ficha antiga, tocar em Editar e salvar sem mudar nada | Remédios e doses continuam iguais |

Repita os passos 2, 5, 6 e 12 com letra Extra e alto contraste. Anote modelo do celular, versão do Android e resultado.

## 14. Critério de aceite

Uma funcionalidade só é considerada pronta quando:

- caminho feliz passa;
- principais erros passam;
- não há crash;
- documentação foi atualizada;
- teste executado está registrado no PR.

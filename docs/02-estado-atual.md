# 02 — Estado atual

> Revisão técnica em 24/12/2026.

## Plataforma

- Android;
- Kotlin 2.4.21;
- Jetpack Compose;
- Android Gradle Plugin 9.3.1;
- Gradle 9.6.0;
- Java/JVM 17;
- minSdk 24;
- compileSdk 37;
- targetSdk 37.

## Fluxo ativo

O launcher atual é `MainActivity`.

O onboarding ativo é `ui/screens/SplashScreen.kt`, implementado com Compose `HorizontalPager`.

## Autenticação

Firebase Authentication está integrado para:

- e-mail e senha;
- cadastro;
- recuperação de senha;
- Google Sign-In;
- logout.

O Idoso entra com autenticação anônima e um código de acesso de uso único gerado pelo responsável. O PIN foi removido.

## Banco

O banco operacional é somente o Firebase Realtime Database.

O Cloud Firestore foi removido das dependências e do armazenamento do perfil.

## Perfil

`model/IdosoState.kt` concentra:

- estado do perfil;
- preferências de acessibilidade;
- persistência das preferências;
- leitura e gravação do perfil em `usuarios/{idosoId}` no Realtime Database.

As preferências de fonte, contraste e leitura de voz agora são persistidas localmente.

## Localização

`LocationRepository` usa `FusedLocationProviderClient`.

A posição é publicada pelo aparelho do idoso em:

`localizacoes/{idosoId}`

A Home e a tela dedicada de localização utilizam o mesmo repositório e o mesmo caminho do Firebase.

## Lembretes

Os lembretes ficam em:

`usuarios/{idosoId}/lembretes/{lembreteId}`

O agendamento local também carrega o `idosoId`. Assim, a tela de alarme consegue marcar o registro correto como concluído.

## Emergência

Os alertas são registrados somente em `emergencias/{idosoId}`.

A localização usada no alerta segue `localizacoes/{idosoId}`.

O serviço em segundo plano agora impede inicialização duplicada de listeners durante múltiplas chamadas de `onStartCommand`.

## Segurança

Correções relevantes desta revisão:

- perfil migrado de Firestore para Realtime Database;
- dependência do Firestore removida;
- localização da Home alinhada ao `LocationRepository`;
- alarmes vinculados ao `idosoId`;
- listeners duplicados do serviço reduzidos;
- preferências locais persistidas;
- documentação do Firebase consolidada.

## Recursos de 24/12/2026

- **Quedas** (`util/DetectorDeQueda.kt`, `services/VigiaDeQueda.kt`): desligado por padrão. É uma ajuda, não um equipamento médico: pode falhar ou tocar sem motivo.
- **Voz** (`util/ComandoVoz.kt`): usa o reconhecimento de voz do celular e frases conhecidas. Não há IA conversacional.
- **Documentos** (`util/LeitorDeDocumento.kt`): até 10 páginas por documento, salvas como imagem no Realtime Database.
- **Controles**: mudam o que aparece no app do idoso; não são uma barreira de segurança no banco.
- **Histórico**: guarda o que foi confirmado a partir desta versão; a tela mostra os últimos 14 dias.

## Mapa, jogos e ficha

- **Mapa**: leituras imprecisas ou antigas são descartadas (`location/FiltroDePosicao.kt`); arrastar o mapa não rola a tela e o ponto só recentraliza com "Voltar ao ponto". Sem `MAPS_API_KEY` em `secrets.properties`, a tela avisa em vez de ficar cinza.
- **Ficha**: idade, sangue, condições, remédios e alergias são escolhidos em listas (`data/OpcoesDaFicha.kt`). O banco continua guardando texto.
- **Jogos**: rodadas de 6 perguntas sorteadas, níveis na memória, dicas e resultado no fim.
- **Animações** (`ui/components/Movimento.kt`): curtas; seguem a opção "Remover animações" do Android.

## Segundo plano

- **Celular do idoso** (`CompanhiaService`): recebe lembretes da família, envia a localização a cada 2 minutos e mostra a ficha na tela bloqueada, se ligada. Começa quando o app é aberto.
- **Celular de quem acompanha** (`AlertaBackgroundService`): pedidos de ajuda, lembretes sem confirmação em 30 minutos e saída da área combinada.

## Limites conhecidos

- depois de reiniciar o celular do idoso, os lembretes voltam sozinhos, mas a localização só volta quando ele abre o app;
- fabricantes com economia de bateria agressiva podem parar os serviços; liberar o app nas opções de bateria;
- não há servidor próprio: os avisos dependem de o celular de quem acompanha estar ligado e com internet.

## Pendências

1. política de retenção de localização;
2. levar ViewModels também para as telas de perfil, contatos e jogos.

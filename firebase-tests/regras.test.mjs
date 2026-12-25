// Testes das Security Rules (database.rules.json) no emulador do Realtime Database.
// Rode com: cd firebase-tests && npm install && npm test

import { readFileSync } from 'node:fs';
import { after, before, beforeEach, describe, test } from 'node:test';
import {
  assertFails,
  assertSucceeds,
  initializeTestEnvironment,
} from '@firebase/rules-unit-testing';

const regras = readFileSync(new URL('../database.rules.json', import.meta.url), 'utf8');
const AGORA = { '.sv': 'timestamp' };

const IDOSO = 'idoso1';
const RESPONSAVEL = 'uid_responsavel';
const CUIDADOR = 'uid_cuidador';
const APARELHO = 'uid_aparelho_idoso';
const ESTRANHO = 'uid_estranho';

let env;

const db = (uid) => (uid ? env.authenticatedContext(uid) : env.unauthenticatedContext()).database();

/** Grava dados sem passar pelas regras, para montar o cenário. */
const semRegras = (fn) => env.withSecurityRulesDisabled((ctx) => fn(ctx.database()));

/** Idoso com o responsável como único membro. */
const cenarioBase = () =>
  semRegras((admin) =>
    admin.ref().set({
      usuarios: {
        [IDOSO]: {
          nome: 'Maria',
          tipo: 'idoso',
          cadastroCompleto: false,
          membros: { [RESPONSAVEL]: { papel: 'responsavel', nome: 'Ana' } },
        },
      },
      vinculos: { [RESPONSAVEL]: { [IDOSO]: 'responsavel' } },
    }),
  );

const criarCodigo = (codigo, papel, { idosoId = IDOSO, criadoEm = Date.now() } = {}) =>
  semRegras((admin) =>
    admin.ref(`codigos_acesso/${codigo}`).set({ idosoId, papel, criadoPor: RESPONSAVEL, criadoEm }),
  );

before(async () => {
  env = await initializeTestEnvironment({
    projectId: 'demo-seniorlink',
    database: { rules: regras },
  });
});

after(async () => {
  await env?.cleanup();
});

beforeEach(async () => {
  await env.clearDatabase();
  await cenarioBase();
});

describe('acesso aos dados do idoso', () => {
  test('visitante sem login não lê nada', async () => {
    await assertFails(db(null).ref(`usuarios/${IDOSO}`).once('value'));
  });

  test('membro lê; quem não é membro não lê', async () => {
    await assertSucceeds(db(RESPONSAVEL).ref(`usuarios/${IDOSO}`).once('value'));
    await assertFails(db(ESTRANHO).ref(`usuarios/${IDOSO}`).once('value'));
  });

  test('ninguém lista o nó usuarios inteiro', async () => {
    await assertFails(db(RESPONSAVEL).ref('usuarios').once('value'));
  });

  test('membro atualiza a ficha e o nome', async () => {
    await assertSucceeds(
      db(RESPONSAVEL).ref(`usuarios/${IDOSO}`).update({ nome: 'Maria Silva', idade: '80', cadastroCompleto: true }),
    );
  });

  test('quem não é membro não altera a ficha', async () => {
    await assertFails(db(ESTRANHO).ref(`usuarios/${IDOSO}/idade`).set('90'));
  });

  test('o tipo do registro não pode ser alterado', async () => {
    await assertFails(db(RESPONSAVEL).ref(`usuarios/${IDOSO}/tipo`).set('responsavel'));
  });

  test('só o responsável apaga o cadastro, e tudo de uma vez', async () => {
    await semRegras((admin) =>
      admin.ref().update({
        [`usuarios/${IDOSO}/membros/${CUIDADOR}`]: { papel: 'cuidador' },
        [`usuarios/${IDOSO}/membros/${APARELHO}`]: { papel: 'idoso' },
        [`documentos/${IDOSO}/d1`]: { nome: 'Exame', tipo: 'Exame', em: 1, paginas: 1 },
        [`documentos_paginas/${IDOSO}/d1/p0`]: 'abc',
        [`localizacoes/${IDOSO}`]: { latitude: 1, longitude: 1 },
        [`emergencias/${IDOSO}`]: { ativo: false },
      }),
    );
    const apagar = (uid) =>
      db(uid).ref().update({
        [`documentos_paginas/${IDOSO}`]: null,
        [`documentos/${IDOSO}`]: null,
        [`localizacoes/${IDOSO}`]: null,
        [`emergencias/${IDOSO}`]: null,
        [`usuarios/${IDOSO}`]: null,
        [`vinculos/${uid}/${IDOSO}`]: null,
      });
    for (const uid of [CUIDADOR, APARELHO, ESTRANHO]) {
      await assertFails(apagar(uid));
      await assertFails(db(uid).ref(`usuarios/${IDOSO}`).remove());
      await assertFails(db(uid).ref(`documentos/${IDOSO}`).remove());
    }
    await assertSucceeds(apagar(RESPONSAVEL));
    await semRegras(async (admin) => {
      const sobrou = (await admin.ref().once('value')).val();
      if (sobrou) throw new Error(`Sobraram dados: ${JSON.stringify(sobrou)}`);
    });
  });
});

describe('criação de idoso', () => {
  test('responsável cria um idoso tendo a si mesmo como membro', async () => {
    await assertSucceeds(
      db(ESTRANHO).ref('usuarios/novo').set({
        nome: 'José',
        tipo: 'idoso',
        cadastroCompleto: false,
        membros: { [ESTRANHO]: { papel: 'responsavel', desde: AGORA } },
      }),
    );
  });

  test('aparelho do idoso pode criar o próprio registro', async () => {
    await assertSucceeds(
      db(APARELHO).ref('usuarios/novo').set({
        nome: 'José',
        tipo: 'idoso',
        membros: { [APARELHO]: { papel: 'idoso' } },
      }),
    );
  });

  test('não cria como cuidador', async () => {
    await assertFails(
      db(ESTRANHO).ref('usuarios/novo').set({
        nome: 'José',
        tipo: 'idoso',
        membros: { [ESTRANHO]: { papel: 'cuidador' } },
      }),
    );
  });

  test('não inclui outra pessoa como membro na criação', async () => {
    await assertFails(
      db(ESTRANHO).ref('usuarios/novo').set({
        nome: 'José',
        tipo: 'idoso',
        membros: {
          [ESTRANHO]: { papel: 'responsavel' },
          [CUIDADOR]: { papel: 'cuidador' },
        },
      }),
    );
  });

  test('não sobrescreve um idoso existente', async () => {
    await assertFails(
      db(ESTRANHO).ref(`usuarios/${IDOSO}`).set({
        nome: 'Invasor',
        tipo: 'idoso',
        membros: { [ESTRANHO]: { papel: 'responsavel' } },
      }),
    );
  });
});

describe('códigos de acesso', () => {
  test('responsável gera código; cuidador não gera', async () => {
    await assertSucceeds(
      db(RESPONSAVEL).ref('codigos_acesso/ABCD2345').set({
        idosoId: IDOSO, papel: 'cuidador', criadoPor: RESPONSAVEL, criadoEm: AGORA,
      }),
    );

    await semRegras((admin) =>
      admin.ref(`usuarios/${IDOSO}/membros/${CUIDADOR}`).set({ papel: 'cuidador' }),
    );
    await assertFails(
      db(CUIDADOR).ref('codigos_acesso/ABCD2346').set({
        idosoId: IDOSO, papel: 'cuidador', criadoPor: CUIDADOR, criadoEm: AGORA,
      }),
    );
  });

  test('quem não é membro não gera código', async () => {
    await assertFails(
      db(ESTRANHO).ref('codigos_acesso/ABCD2345').set({
        idosoId: IDOSO, papel: 'responsavel', criadoPor: ESTRANHO, criadoEm: AGORA,
      }),
    );
  });

  test('código com formato inválido é recusado', async () => {
    for (const codigo of ['ABC', 'ABCD234O', 'abcd2345', 'ABCD23451']) {
      await assertFails(
        db(RESPONSAVEL).ref(`codigos_acesso/${codigo}`).set({
          idosoId: IDOSO, papel: 'idoso', criadoPor: RESPONSAVEL, criadoEm: AGORA,
        }),
      );
    }
  });

  test('não sobrescreve um código existente', async () => {
    await criarCodigo('ABCD2345', 'cuidador');
    await assertFails(
      db(RESPONSAVEL).ref('codigos_acesso/ABCD2345').set({
        idosoId: IDOSO, papel: 'responsavel', criadoPor: RESPONSAVEL, criadoEm: AGORA,
      }),
    );
  });

  test('um código específico pode ser lido, mas a lista não', async () => {
    await criarCodigo('ABCD2345', 'cuidador');
    await assertSucceeds(db(ESTRANHO).ref('codigos_acesso/ABCD2345').once('value'));
    await assertFails(db(ESTRANHO).ref('codigos_acesso').once('value'));
  });
});

describe('entrar com código', () => {
  const entrar = (uid, codigo, papel) =>
    db(uid).ref(`usuarios/${IDOSO}/membros/${uid}`).set({ papel, codigo, nome: 'Teste', desde: AGORA });

  test('cuidador entra com código válido e passa a ler os dados', async () => {
    await criarCodigo('ABCD2345', 'cuidador');
    await assertSucceeds(entrar(CUIDADOR, 'ABCD2345', 'cuidador'));
    await assertSucceeds(db(CUIDADOR).ref(`vinculos/${CUIDADOR}/${IDOSO}`).set('cuidador'));
    await assertSucceeds(db(CUIDADOR).ref(`usuarios/${IDOSO}`).once('value'));
    // código é de uso único: quem acabou de entrar pode apagá-lo
    await assertSucceeds(db(CUIDADOR).ref('codigos_acesso/ABCD2345').remove());
  });

  test('não é possível pegar um papel diferente do código', async () => {
    await criarCodigo('ABCD2345', 'cuidador');
    await assertFails(entrar(CUIDADOR, 'ABCD2345', 'responsavel'));
  });

  test('código de outro idoso não serve', async () => {
    await criarCodigo('ABCD2345', 'cuidador', { idosoId: 'outro' });
    await assertFails(entrar(CUIDADOR, 'ABCD2345', 'cuidador'));
  });

  test('código expirado não serve', async () => {
    await criarCodigo('ABCD2345', 'cuidador', { criadoEm: Date.now() - 49 * 60 * 60 * 1000 });
    await assertFails(entrar(CUIDADOR, 'ABCD2345', 'cuidador'));
  });

  test('sem código não há como entrar', async () => {
    await assertFails(db(ESTRANHO).ref(`usuarios/${IDOSO}/membros/${ESTRANHO}`).set({ papel: 'cuidador' }));
  });

  test('não se pode inscrever outra pessoa com o código', async () => {
    await criarCodigo('ABCD2345', 'cuidador');
    await assertFails(
      db(ESTRANHO).ref(`usuarios/${IDOSO}/membros/${CUIDADOR}`).set({ papel: 'cuidador', codigo: 'ABCD2345' }),
    );
  });
});

describe('remover acesso', () => {
  beforeEach(async () => {
    await semRegras((admin) =>
      admin.ref(`usuarios/${IDOSO}/membros`).update({
        [CUIDADOR]: { papel: 'cuidador' },
        [APARELHO]: { papel: 'idoso' },
      }),
    );
  });

  test('responsável remove cuidador e o aparelho do idoso', async () => {
    await assertSucceeds(db(RESPONSAVEL).ref(`usuarios/${IDOSO}/membros/${CUIDADOR}`).remove());
    await assertSucceeds(db(RESPONSAVEL).ref(`usuarios/${IDOSO}/membros/${APARELHO}`).remove());
    await assertFails(db(CUIDADOR).ref(`usuarios/${IDOSO}`).once('value'));
  });

  test('cuidador não remove outras pessoas nem promove a si mesmo', async () => {
    await assertFails(db(CUIDADOR).ref(`usuarios/${IDOSO}/membros/${RESPONSAVEL}`).remove());
    await assertFails(db(CUIDADOR).ref(`usuarios/${IDOSO}/membros/${CUIDADOR}/papel`).set('responsavel'));
    await assertFails(
      db(CUIDADOR).ref(`usuarios/${IDOSO}/membros/${ESTRANHO}`).set({ papel: 'cuidador' }),
    );
  });

  test('qualquer membro pode sair por conta própria', async () => {
    await assertSucceeds(db(CUIDADOR).ref(`usuarios/${IDOSO}/membros/${CUIDADOR}`).remove());
  });
});

describe('vínculos', () => {
  test('cada conta lê só os próprios vínculos', async () => {
    await assertSucceeds(db(RESPONSAVEL).ref(`vinculos/${RESPONSAVEL}`).once('value'));
    await assertFails(db(ESTRANHO).ref(`vinculos/${RESPONSAVEL}`).once('value'));
  });

  test('não cria vínculo com idoso de quem não é membro', async () => {
    await assertFails(db(ESTRANHO).ref(`vinculos/${ESTRANHO}/${IDOSO}`).set('responsavel'));
  });

  test('não escreve nos vínculos de outra conta', async () => {
    await assertFails(db(RESPONSAVEL).ref(`vinculos/${ESTRANHO}/${IDOSO}`).set('responsavel'));
  });

  test('pode apagar o próprio vínculo órfão', async () => {
    await semRegras((admin) => admin.ref(`vinculos/${ESTRANHO}/${IDOSO}`).set('cuidador'));
    await assertSucceeds(db(ESTRANHO).ref(`vinculos/${ESTRANHO}/${IDOSO}`).remove());
  });
});

describe('localização e emergência', () => {
  test('membro publica e lê a localização', async () => {
    await assertSucceeds(
      db(RESPONSAVEL).ref(`localizacoes/${IDOSO}`).set({ latitude: -23.5, longitude: -46.6, precisao: 10, timestamp: AGORA }),
    );
    await assertSucceeds(db(RESPONSAVEL).ref(`localizacoes/${IDOSO}`).once('value'));
  });

  test('coordenadas inválidas são recusadas', async () => {
    await assertFails(db(RESPONSAVEL).ref(`localizacoes/${IDOSO}`).set({ latitude: 200, longitude: 0 }));
    await assertFails(db(RESPONSAVEL).ref(`localizacoes/${IDOSO}`).set({ latitude: 'x', longitude: 0 }));
  });

  test('quem não é membro não vê nem altera a localização', async () => {
    await assertFails(db(ESTRANHO).ref(`localizacoes/${IDOSO}`).once('value'));
    await assertFails(db(ESTRANHO).ref(`localizacoes/${IDOSO}`).set({ latitude: 0, longitude: 0 }));
  });

  test('membro aciona e encerra emergência; estranho não', async () => {
    await assertSucceeds(
      db(RESPONSAVEL).ref(`emergencias/${IDOSO}`).set({ ativo: true, idosoId: IDOSO, nomeIdoso: 'Maria', timestamp: AGORA }),
    );
    await assertSucceeds(db(RESPONSAVEL).ref(`emergencias/${IDOSO}`).update({ ativo: false }));
    await assertFails(db(ESTRANHO).ref(`emergencias/${IDOSO}`).update({ ativo: true }));
    await assertFails(db(ESTRANHO).ref(`emergencias/${IDOSO}`).once('value'));
  });

  test('membro avisa que está atendendo só em nome próprio', async () => {
    await assertSucceeds(
      db(RESPONSAVEL).ref(`emergencias/${IDOSO}`).set({ ativo: true, idosoId: IDOSO, nomeIdoso: 'Maria', timestamp: AGORA }),
    );
    const atendentes = `emergencias/${IDOSO}/atendentes`;
    await assertSucceeds(db(RESPONSAVEL).ref(`${atendentes}/${RESPONSAVEL}`).set({ nome: 'Ana', em: AGORA }));
    await assertFails(db(RESPONSAVEL).ref(`${atendentes}/${CUIDADOR}`).set({ nome: 'Júlia', em: AGORA }));
    await assertFails(db(ESTRANHO).ref(`${atendentes}/${ESTRANHO}`).set({ nome: 'Estranho', em: AGORA }));
    await assertSucceeds(db(RESPONSAVEL).ref(`emergencias/${IDOSO}`).update({ ativo: false }));
  });

  test('documentos só para quem é membro e dentro dos limites', async () => {
    const meta = { nome: 'Exame', tipo: 'Exame', em: Date.now(), por: 'Ana', paginas: 1 };
    const pagina = (uid) => db(uid).ref(`documentos_paginas/${IDOSO}/d1/p0`);
    await assertSucceeds(pagina(RESPONSAVEL).set('abc'));
    await assertSucceeds(db(RESPONSAVEL).ref(`documentos/${IDOSO}/d1`).set(meta));
    await assertSucceeds(pagina(RESPONSAVEL).once('value'));
    await assertFails(pagina(ESTRANHO).once('value'));
    await assertFails(pagina(ESTRANHO).set('abc'));
    await assertFails(db(ESTRANHO).ref(`documentos/${IDOSO}`).once('value'));
    await assertFails(db(ESTRANHO).ref(`documentos/${IDOSO}/d2`).set(meta));
    await assertFails(db(RESPONSAVEL).ref(`documentos/${IDOSO}/d3`).set({ ...meta, paginas: 11 }));
    await assertFails(db(RESPONSAVEL).ref(`documentos_paginas/${IDOSO}/d1/outra`).set('abc'));
    await assertFails(db(RESPONSAVEL).ref(`documentos_paginas/${IDOSO}/d1/p1`).set('x'.repeat(900001)));
    await assertSucceeds(db(RESPONSAVEL).ref(`documentos_paginas/${IDOSO}/d1`).remove());
    await assertSucceeds(db(RESPONSAVEL).ref(`documentos/${IDOSO}/d1`).remove());
  });

  test('marcar lembrete grava o histórico na mesma operação', async () => {
    const mudanca = {
      'lembretes/l1/concluido': true,
      'historico/2026-12-24/l1': { titulo: 'Losartana', horario: '08:00', hora: '08:04', por: 'Ana' },
    };
    await assertSucceeds(db(RESPONSAVEL).ref(`usuarios/${IDOSO}`).update(mudanca));
    await assertFails(db(ESTRANHO).ref(`usuarios/${IDOSO}`).update(mudanca));
  });

  test('esquecimentos e área só para quem é membro', async () => {
    const base = `usuarios/${IDOSO}`;
    const registro = { tipo: 'Remédio', texto: 'Losartana', em: Date.now(), por: 'Ana', automatico: false };
    await assertSucceeds(db(RESPONSAVEL).ref(`${base}/esquecimentos/a`).set(registro));
    await assertSucceeds(db(RESPONSAVEL).ref(`${base}/area`).set({ latitude: -23.5, longitude: -46.5, raio: 2000 }));
    await assertSucceeds(db(RESPONSAVEL).ref(`${base}/area`).remove());
    await assertFails(db(ESTRANHO).ref(`${base}/esquecimentos/b`).set(registro));
    await assertFails(db(ESTRANHO).ref(`${base}/esquecimentos`).once('value'));
    await assertFails(db(ESTRANHO).ref(`${base}/area`).set({ latitude: 0, longitude: 0, raio: 1 }));
  });

  test('membro apaga a localização ao parar de compartilhar', async () => {
    await assertSucceeds(db(RESPONSAVEL).ref(`localizacoes/${IDOSO}`).set({ latitude: -23.5, longitude: -46.5 }));
    await assertSucceeds(db(RESPONSAVEL).ref(`localizacoes/${IDOSO}`).remove());
    await assertFails(db(ESTRANHO).ref(`localizacoes/${IDOSO}`).remove());
  });
});

describe('ranking', () => {
  test('logado lê o ranking e grava só o próprio placar', async () => {
    await assertSucceeds(db(ESTRANHO).ref('ranking_idosos').once('value'));
    await assertSucceeds(db(ESTRANHO).ref(`ranking_idosos/${ESTRANHO}`).set({ nome: 'Zé', avatar: '🌟', pontos: 10 }));
    await assertFails(db(ESTRANHO).ref(`ranking_idosos/${RESPONSAVEL}`).set({ nome: 'Zé', avatar: '🌟', pontos: 999 }));
    await assertFails(db(ESTRANHO).ref(`ranking_idosos/${ESTRANHO}`).set({ nome: 'Zé', avatar: '🌟', pontos: -5 }));
  });

  test('sem login não lê o ranking', async () => {
    await assertFails(db(null).ref('ranking_idosos').once('value'));
  });
});

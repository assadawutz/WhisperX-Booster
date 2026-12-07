import { test, describe, before, after } from 'node:test';
import fs from 'node:fs';
import { createRequire } from 'node:module';

const require = createRequire(import.meta.url);
const {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails
} = require('@firebase/rules-unit-testing');
const {
  doc,
  getDoc,
  getDocs,
  setDoc,
  updateDoc,
  deleteDoc,
  collection,
  query,
  orderBy,
  limit,
  serverTimestamp,
  Timestamp
} = require('firebase/firestore');

const PROJECT_ID = 'gen-lang-client-0194893100';
const DATABASE_ID = 'ai-studio-android-gt50prog-66571bf2-8e01-480e-bc4b-5addc1a7b36e';

let testEnv;

function validCloudProfilePayload(uid, overrides = {}) {
  return {
    userId: uid,
    name: 'Carry Rapid Kite',
    heroName: 'Violet / Hayate',
    role: 'MARKSMAN',
    activeProfile: true,
    payloadJson: '{"name":"Carry Rapid Kite","heroName":"Violet / Hayate"}',
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
    ...overrides
  };
}

function validMatchSessionPayload(uid, overrides = {}) {
  return {
    userId: uid,
    profileName: 'Carry Rapid Kite',
    heroName: 'Violet / Hayate',
    avgFps: 120,
    peakCpuTempC: 42.5,
    peakGpuTempC: 40.2,
    avgPingMs: 18,
    triggerPressCount: 215,
    durationSec: 940,
    readinessScore: 95,
    createdAt: serverTimestamp(),
    ...overrides
  };
}

describe('GT50 Booster Firestore Security Rules', () => {
  before(async () => {
    testEnv = await initializeTestEnvironment({
      projectId: PROJECT_ID,
      firestore: {
        host: '127.0.0.1',
        port: 8085,
        databaseId: DATABASE_ID,
        rules: fs.readFileSync('firestore.rules', 'utf8')
      }
    });
  });

  after(async () => {
    if (testEnv) await testEnv.cleanup();
  });

  test('authenticated owner can create, read, list, partial-update, and delete cloud_profiles', async () => {
    const db = testEnv.authenticatedContext('userA').firestore(DATABASE_ID);
    const ref = doc(db, 'users', 'userA', 'cloud_profiles', 'prof_1');
    await assertSucceeds(setDoc(ref, validCloudProfilePayload('userA')));
    await assertSucceeds(getDoc(ref));

    const q = query(
      collection(db, 'users', 'userA', 'cloud_profiles'),
      orderBy('updatedAt', 'desc'),
      limit(20)
    );
    await assertSucceeds(getDocs(q));

    await assertSucceeds(
      updateDoc(ref, {
        name: 'Updated Kite Pro',
        activeProfile: false,
        updatedAt: serverTimestamp()
      })
    );

    await assertSucceeds(deleteDoc(ref));
  });

  test('authenticated owner can create, list, and delete match_sessions', async () => {
    const db = testEnv.authenticatedContext('userA').firestore(DATABASE_ID);
    const ref = doc(db, 'users', 'userA', 'match_sessions', 'sess_1');
    await assertSucceeds(setDoc(ref, validMatchSessionPayload('userA')));

    const q = query(
      collection(db, 'users', 'userA', 'match_sessions'),
      orderBy('createdAt', 'desc'),
      limit(25)
    );
    await assertSucceeds(getDocs(q));
    await assertSucceeds(deleteDoc(ref));
  });

  test('unauthenticated requests are denied for reads and writes', async () => {
    const unauthDb = testEnv.unauthenticatedContext().firestore(DATABASE_ID);
    await assertFails(getDoc(doc(unauthDb, 'users', 'userA', 'cloud_profiles', 'prof_1')));
    await assertFails(
      setDoc(
        doc(unauthDb, 'users', 'userA', 'cloud_profiles', 'prof_unauth'),
        validCloudProfilePayload('userA')
      )
    );
    await assertFails(getDocs(collection(unauthDb, 'users', 'userA', 'match_sessions')));
  });

  test('cross-user access and spoofing userId are denied', async () => {
    const dbA = testEnv.authenticatedContext('userA').firestore(DATABASE_ID);
    const dbB = testEnv.authenticatedContext('userB').firestore(DATABASE_ID);

    await assertSucceeds(
      setDoc(doc(dbA, 'users', 'userA', 'cloud_profiles', 'prof_owned'), validCloudProfilePayload('userA'))
    );
    await assertFails(getDoc(doc(dbB, 'users', 'userA', 'cloud_profiles', 'prof_owned')));
    await assertFails(deleteDoc(doc(dbB, 'users', 'userA', 'cloud_profiles', 'prof_owned')));
    await assertFails(
      setDoc(doc(dbB, 'users', 'userA', 'cloud_profiles', 'spoof'), validCloudProfilePayload('userA'))
    );
    await assertFails(
      setDoc(doc(dbB, 'users', 'userB', 'cloud_profiles', 'spoof_uid'), validCloudProfilePayload('userA'))
    );
  });

  test('rejects @DocumentId id leaked into body, ghost fields, oversized strings, and future timestamps', async () => {
    const db = testEnv.authenticatedContext('userA').firestore(DATABASE_ID);

    await assertFails(
      setDoc(
        doc(db, 'users', 'userA', 'cloud_profiles', 'bad_id_body'),
        validCloudProfilePayload('userA', { id: 'bad_id_body' })
      )
    );
    await assertFails(
      setDoc(
        doc(db, 'users', 'userA', 'cloud_profiles', 'bad_ghost'),
        validCloudProfilePayload('userA', { extraHackerField: true })
      )
    );
    await assertFails(
      setDoc(
        doc(db, 'users', 'userA', 'cloud_profiles', 'bad_name'),
        validCloudProfilePayload('userA', { name: 'X'.repeat(90) })
      )
    );
    await assertFails(
      setDoc(
        doc(db, 'users', 'userA', 'match_sessions', 'bad_future_ts'),
        validMatchSessionPayload('userA', {
          createdAt: Timestamp.fromMillis(Date.now() + 600_000)
        })
      )
    );
    await assertFails(
      setDoc(
        doc(db, 'users', 'userA', 'match_sessions', 'bad_fps'),
        validMatchSessionPayload('userA', { avgFps: 999 })
      )
    );
  });

  test('rejects mutating immutable createdAt or userId on cloud_profiles update and rejects match_sessions update', async () => {
    const db = testEnv.authenticatedContext('userA').firestore(DATABASE_ID);
    const profRef = doc(db, 'users', 'userA', 'cloud_profiles', 'prof_immut');
    await assertSucceeds(setDoc(profRef, validCloudProfilePayload('userA')));

    await assertFails(
      updateDoc(profRef, {
        createdAt: Timestamp.fromMillis(Date.now() - 10_000)
      })
    );
    await assertFails(
      updateDoc(profRef, {
        userId: 'userB'
      })
    );

    const sessRef = doc(db, 'users', 'userA', 'match_sessions', 'sess_immut');
    await assertSucceeds(setDoc(sessRef, validMatchSessionPayload('userA')));
    await assertFails(updateDoc(sessRef, { avgFps: 144 }));
  });
});

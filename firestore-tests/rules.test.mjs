import {readFileSync} from 'node:fs';
import {test,before,after,beforeEach} from 'node:test';
import {initializeTestEnvironment,assertFails,assertSucceeds} from '@firebase/rules-unit-testing';
import {doc,getDoc,getDocs,setDoc,deleteDoc,collection,collectionGroup} from 'firebase/firestore';

let env;
const tables=['lots','buys','orders','settings'];
before(async()=>{env=await initializeTestEnvironment({projectId:'demo-fridgemate',firestore:{rules:readFileSync('../firestore.rules','utf8')}})});
beforeEach(()=>env.clearFirestore());
after(()=>env.cleanup());

test('owner can read, write, list and delete every table',async()=>{
  const db=env.authenticatedContext('lan').firestore();
  for(const t of tables){
    const d=doc(db,'users','lan',t,'1');
    await assertSucceeds(setDoc(d,{name:'x'}));
    await assertSucceeds(getDoc(d));
    await assertSucceeds(getDocs(collection(db,'users','lan',t)));
    await assertSucceeds(deleteDoc(d));
  }
  await assertSucceeds(setDoc(doc(db,'users','lan'),{a:1}));
});
test('another user can do nothing',async()=>{
  await env.withSecurityRulesDisabled(c=>setDoc(doc(c.firestore(),'users/lan/lots/1'),{name:'x'}));
  const db=env.authenticatedContext('minh').firestore();
  for(const t of tables){
    const d=doc(db,'users','lan',t,'1');
    await assertFails(getDoc(d)); await assertFails(setDoc(d,{name:'y'})); await assertFails(deleteDoc(d));
    await assertFails(getDocs(collection(db,'users','lan',t)));
    await assertFails(getDocs(collectionGroup(db,t)));
  }
});
test('signed-out visitor can do nothing',async()=>{
  const db=env.unauthenticatedContext().firestore();
  await assertFails(getDoc(doc(db,'users/lan/lots/1')));
  await assertFails(setDoc(doc(db,'users/lan/lots/1'),{name:'y'}));
});
test('nothing outside users is open',async()=>{
  const db=env.authenticatedContext('lan').firestore();
  await assertFails(getDoc(doc(db,'other/1')));
  await assertFails(setDoc(doc(db,'other/1'),{a:1}));
});

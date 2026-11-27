const { initializeApp, cert } = require('firebase-admin/app');
const { getAuth } = require('firebase-admin/auth');
const { getFirestore } = require('firebase-admin/firestore');
const { getMessaging } = require('firebase-admin/messaging');
const path = require('path');

//Locally the key sits in config/ (gitignored). On Render it's uploaded as a Secret File,
//and FIREBASE_KEY_PATH tells the API where to find it (/etc/secrets/serviceAccountKey.json).
const keyPath = process.env.FIREBASE_KEY_PATH || path.join(__dirname, 'serviceAccountKey.json');
const serviceAccount = require(keyPath);

const app = initializeApp({
    credential: cert(serviceAccount)
});

const auth = getAuth(app);
const db = getFirestore(app);
//Part 3: Firebase Cloud Messaging, used by services/pushService.js to send push notifications
const messaging = getMessaging(app);

module.exports = { auth, db, messaging };
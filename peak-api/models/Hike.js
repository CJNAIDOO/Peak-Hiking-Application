const { db } = require('../config/firebase');

const hikesCollection = db.collection('hikes');

/*
    Document id = `${userId}_${remoteId}`.
    remoteId is a UUID generated on the phone when the hike starts. Combining it with the
    owner's id (same idea as bookmarkDocId in Trail.js) means:
      - re-uploading the same hike overwrites the same document, so offline retries never
        create duplicates (idempotent sync);
      - two users can never collide, even if their phones generated the same remoteId.
*/
const hikeDocId = (userId, remoteId) => `${userId}_${remoteId}`;

//Creates or overwrites one hike. Returns { hike, created } so the controller can answer 201 vs 200.
const upsert = async (userId, hike) => {
    const docRef = hikesCollection.doc(hikeDocId(userId, hike.remoteId));
    const existing = await docRef.get();
    const now = new Date().toISOString();

    const data = {
        userId,
        remoteId: hike.remoteId,
        startTime: hike.startTime,
        endTime: hike.endTime,
        movingTimeMs: hike.movingTimeMs,
        distanceMeters: hike.distanceMeters,
        elevationGainMeters: hike.elevationGainMeters,
        //createdAt is kept from the first upload; updatedAt changes on every re-send
        createdAt: existing.exists ? existing.data().createdAt : now,
        updatedAt: now
    };

    await docRef.set(data);
    return { hike: { hikeId: docRef.id, ...data }, created: !existing.exists };
};

//All hikes for one user, newest first. Sorted here rather than with orderBy() so Firestore
//doesn't need a composite index for (userId, startTime).
const findByUser = async (userId) => {
    const snapshot = await hikesCollection.where('userId', '==', userId).get();
    return snapshot.docs
        .map(doc => ({ hikeId: doc.id, ...doc.data() }))
        .sort((a, b) => b.startTime - a.startTime);
};

module.exports = { upsert, findByUser };
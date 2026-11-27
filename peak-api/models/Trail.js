const { db } = require('../config/firebase');

const trailsCollection = db.collection('trails');
const bookmarksCollection = db.collection('bookmarks');

const getAll = async () => {
    const snapshot = await trailsCollection.get();
    return snapshot.docs.map(doc => ({ trailId: doc.id, ...doc.data() }));
};

const findById = async (trailId) => {
    const doc = await trailsCollection.doc(trailId).get();
    if (!doc.exists) return null;
    return { trailId: doc.id, ...doc.data() };
};

//code attribution
//this method was taken from
//Hackernoon
//https://hackernoon.com/how-to-implement-a-geo-location-module-using-the-haversine-formula
//Joao Esperancinha
//https://hackernoon.com/u/jesperancinha
const distanceKmBetween = (lat1, lng1, lat2, lng2) => {
    /*
        Haversine formula to cacl straight-line distance in km between two lat/lng points.
        Good enough for "proximity" sorting; doesn't account
        for actual road/trail routing distance, just approximate closeness.
    */
    const R = 6371;
    const dLat = (lat2 - lat1) * Math.PI / 180;
    const dLng = (lng2 - lng1) * Math.PI / 180;
    const a =
        Math.sin(dLat / 2) ** 2 +
        Math.cos(lat1 * Math.PI / 180) * Math.cos(lat2 * Math.PI / 180) *
        Math.sin(dLng / 2) ** 2;
    return R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
};

const bookmarkDocId = (userId, trailId) => `${userId}_${trailId}`;

const isBookmarked = async (userId, trailId) => {
    const doc = await bookmarksCollection.doc(bookmarkDocId(userId, trailId)).get();
    return doc.exists;
};

const addBookmark = async (userId, trailId) => {
    await bookmarksCollection.doc(bookmarkDocId(userId, trailId)).set({
        userId, trailId, createdAt: new Date().toISOString()
    });
};

const removeBookmark = async (userId, trailId) => {
    await bookmarksCollection.doc(bookmarkDocId(userId, trailId)).delete();
};

const getBookmarkedTrailIds = async (userId) => {
    const snapshot = await bookmarksCollection.where('userId', '==', userId).get();
    return snapshot.docs.map(doc => doc.data().trailId);
};

module.exports = {
    getAll, findById, distanceKmBetween,
    isBookmarked, addBookmark, removeBookmark, getBookmarkedTrailIds
};
const Trail = require('../models/Trail');

// GET /api/trails?difficulty=Easy&sortBy=popularity|proximity&search=drak&lat=..&lng=..
const getTrails = async (req, res, next) => {
    try {
            const { difficulty, sortBy, search, lat, lng } = req.query;

            let trails = await Trail.getAll();

            if (difficulty) {
                trails = trails.filter(t => t.difficulty.toLowerCase() === difficulty.toLowerCase());
            }

            if (search) {
                const term = search.toLowerCase();
                trails = trails.filter(t =>
                    t.name.toLowerCase().includes(term) ||
                    t.region.toLowerCase().includes(term)
                );
            }

            if (sortBy === 'proximity') {

                if (!lat || !lng) {
                    return res.status(400).json({ error: 'lat and lng are required for proximity sorting', code: 'LOCATION_REQUIRED' });
                }
            
                const userLat = parseFloat(lat);
                const userLng = parseFloat(lng);
                const MAX_PROXIMITY_KM = 100;
                //filters out only trails within 100km of current location
                trails = trails
                .map(t => ({ ...t, distanceFromUserKm: Trail.distanceKmBetween(userLat, userLng, t.latitude, t.longitude) }))
                .filter(t => t.distanceFromUserKm <= MAX_PROXIMITY_KM)
                .sort((a, b) => a.distanceFromUserKm - b.distanceFromUserKm);
            }
            else if (sortBy === 'popularity') {
                const MIN_POPULARITY = 75;
                trails = trails
                .filter(t => t.popularity > MIN_POPULARITY)
                .sort((a, b) => b.popularity - a.popularity);
            }

            const bookmarkedIds = req.user ? await Trail.getBookmarkedTrailIds(req.user.userId) : [];
            trails = trails.map(t => ({ ...t, isBookmarked: bookmarkedIds.includes(t.trailId) }));

            res.status(200).json({ trails });
        } catch (error) {
        next(error);
    }
};

const toggleBookmark = async (req, res, next) => {

    try {
        
        const { trailId } = req.params;
        const trail = await Trail.findById(trailId);
        if (!trail) return res.status(404).json({ error: 'Trail not found', code: 'TRAIL_NOT_FOUND' });

        const already = await Trail.isBookmarked(req.user.userId, trailId);
        if (already) {
            await Trail.removeBookmark(req.user.userId, trailId);
        } else {
            await Trail.addBookmark(req.user.userId, trailId);
        }

        res.status(200).json({ bookmarked: !already });
    } catch (error) {
        next(error);
    }
};

const getMyBookmarks = async (req, res, next) => {
    try {
        
        const allTrails = await Trail.getAll();
        const bookmarkedIds = await Trail.getBookmarkedTrailIds(req.user.userId);
        const trails = allTrails
            .filter(t => bookmarkedIds.includes(t.trailId))
            .map(t => ({ ...t, isBookmarked: true }));

        res.status(200).json({ trails });
    } catch (error) {
        next(error);
    }
};

module.exports = { getTrails, toggleBookmark, getMyBookmarks };
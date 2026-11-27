require('dotenv').config();
const { db } = require('../config/firebase');

// Coordinates are approximate real locations in South Africa.
const trails = [
    { name: 'Drakensberg Rim Loop', region: 'uKhahlamba-Drakensberg Park, KZN', difficulty: 'Moderate', distanceKm: 9.8, elevationGainM: 320, latitude: -28.75, longitude: 28.9, popularity: 98 },
    { name: 'Golden Gate Highlands', region: 'Free State', difficulty: 'Easy', distanceKm: 6.2, elevationGainM: 150, latitude: -28.5, longitude: 28.62, popularity: 76 },
    { name: 'Sentinel Peak Trail', region: 'Drakensberg, KZN', difficulty: 'Hard', distanceKm: 13.5, elevationGainM: 850, latitude: -28.77, longitude: 28.88, popularity: 64 },
    { name: 'Modderfontein Reserve', region: 'Lethabong', difficulty: 'Easy', distanceKm: 8.3, elevationGainM: 90, latitude: -26.08, longitude: 28.15, popularity: 54 },
    { name: 'Emmarentia Dam Loop', region: 'Randburg', difficulty: 'Moderate', distanceKm: 14.2, elevationGainM: 210, latitude: -26.15, longitude: 28.0, popularity: 82 },
    { name: 'Faerie Glen Pretoria', region: 'Pretoria', difficulty: 'Hard', distanceKm: 21, elevationGainM: 480, latitude: -25.78, longitude: 28.31, popularity: 41 }
];

const seed = async () => {
    for (const trail of trails) {
        await db.collection('trails').add(trail);
        console.log(`Added: ${trail.name}`);
    }
    console.log('Done seeding trails.');
    process.exit(0);
};

seed().catch(err => {
    console.error(err);
    process.exit(1);
});
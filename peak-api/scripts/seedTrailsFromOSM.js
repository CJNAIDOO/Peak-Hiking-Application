require('dotenv').config();
const { db } = require('../config/firebase');

// Bounding boxes covering South Africa extensively
const BOUNDING_BOXES = [
    // KwaZulu-Natal
    { name: 'Drakensberg', box: '-30.5,28.5,-28.0,30.0' },
    { name: 'Midlands & Oribi Gorge', box: '-30.7,29.7,-29.5,30.6' },

    // Gauteng
    { name: 'Gauteng', box: '-26.5,27.5,-25.5,28.5' },

    // Western Cape
    { name: 'Cape Peninsula', box: '-34.4,18.3,-33.8,18.6' },
    { name: 'Cederberg', box: '-32.6,19.0,-31.8,19.5' },
    { name: 'Garden Route', box: '-34.1,22.5,-33.7,23.5' },
    { name: 'Boland (Stellenbosch/Franschhoek)', box: '-34.0,18.8,-33.7,19.3' },
    { name: 'Overberg & Hermanus', box: '-34.5,19.0,-34.2,19.6' },

    // Eastern Cape
    { name: 'Amatola & Hogsback', box: '-32.6,26.8,-32.3,27.2' },
    { name: 'Addo & Baviaanskloof', box: '-33.6,23.5,-33.2,25.8' },

    // Mpumalanga
    { name: 'Blyde River / Panorama Route', box: '-25.1,30.7,-24.5,31.2' },
    { name: 'Sudwala & Barberton Mountainlands', box: '-25.9,30.9,-25.6,31.3' },

    // Free State
    { name: 'Golden Gate & Eastern Free State', box: '-28.6,28.4,-28.3,28.8' },

    // Limpopo
    { name: 'Soutpansberg', box: '-23.1,29.4,-22.7,30.3' },
    { name: 'Waterberg', box: '-24.4,27.8,-23.7,28.6' },

    // North West
    { name: 'Magaliesberg', box: '-25.9,27.3,-25.7,28.1' },

    // Northern Cape
    { name: 'Richtersveld', box: '-28.6,16.9,-28.0,17.4' },
    { name: 'Augrabies', box: '-28.7,20.2,-28.4,20.5' }
];

const OVERPASS_URL = 'https://overpass-api.de/api/interpreter';
const ELEVATION_URL = 'https://api.open-elevation.com/api/v1/lookup';

//code attribution
//this method was taken from hackernoon
//https://hackernoon.com/how-to-implement-a-geo-location-module-using-the-haversine-formula
//joao esperancinha
//https://hackernoon.com/u/jesperancinha
//Haversine distance in km between two lat/lng points.
function haversineKm(lat1, lon1, lat2, lon2) {
    const R = 6371;
    const dLat = (lat2 - lat1) * Math.PI / 180;
    const dLon = (lon2 - lon1) * Math.PI / 180;
    const a =
        Math.sin(dLat / 2) ** 2 +
        Math.cos(lat1 * Math.PI / 180) * Math.cos(lat2 * Math.PI / 180) *
        Math.sin(dLon / 2) ** 2;
    return R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
}

function computeDifficulty(distanceKm) {
    if (distanceKm < 8) return 'Easy';
    if (distanceKm <= 15) return 'Moderate';
    return 'Hard';
}

async function fetchOsmTrails(box, retries = 3) {
    const query = `
        [out:json][timeout:60];
        relation["route"="hiking"](${box});
        out body;
        >;
        out skel qt;
    `;

    for (let attempt = 1; attempt <= retries; attempt++) {
        try {
            const response = await fetch(OVERPASS_URL, {
                method: 'POST',
                body: `data=${encodeURIComponent(query)}`,
                headers: {
                    'Content-Type': 'application/x-www-form-urlencoded',
                    'User-Agent': 'PeakApp-POE-Seed-Script/1.0 (student project)',
                    'Accept': 'application/json'
                }
            });

            if (!response.ok) {
                throw new Error(`Overpass API returned ${response.status}`);
            }

            return response.json();
        } catch (error) {
            if (attempt === retries) throw error;
            console.log(`  Attempt ${attempt} failed (${error.message}), retrying in 10s...`);
            await new Promise(resolve => setTimeout(resolve, 10000));
        }
    }
}

// Reconstructs approximate trail geometry from OSM's relation/way/node structure.
// regionName is passed in from the bounding box queried, used as a
// sensible fallback when OSM doesn't tag an explicit region on the relation.
function parseOsmData(osmData, regionName) {
    const nodes = new Map();
    const ways = new Map();
    const relations = [];

    for (const el of osmData.elements) {
        if (el.type === 'node') {
            nodes.set(el.id, { lat: el.lat, lon: el.lon });
        } else if (el.type === 'way') {
            ways.set(el.id, el.nodes);
        } else if (el.type === 'relation') {
            relations.push(el);
        }
    }

    const trails = [];

    for (const rel of relations) {
        const name = rel.tags?.name;
        if (!name) continue; // skip unnamed relations, not useful for display

        const wayMembers = rel.members.filter(m => m.type === 'way');
        const points = [];

        for (const member of wayMembers) {
            const nodeIds = ways.get(member.ref);
            if (!nodeIds) continue;
            for (const nodeId of nodeIds) {
                const point = nodes.get(nodeId);
                if (point) points.push(point);
            }
        }

        if (points.length < 2) continue; // not enough geometry to be useful

        let distanceKm = 0;
        for (let i = 1; i < points.length; i++) {
            distanceKm += haversineKm(
                points[i - 1].lat, points[i - 1].lon,
                points[i].lat, points[i].lon
            );
        }

        // Skip unreasonably short/long results
        if (distanceKm < 1 || distanceKm > 60) continue;

        trails.push({
            name,
            region: rel.tags?.['addr:region'] || regionName,
            distanceKm: Math.round(distanceKm * 10) / 10,
            latitude: points[0].lat,
            longitude: points[0].lon,
            samplePoints: [
                points[0],
                points[Math.floor(points.length / 2)],
                points[points.length - 1]
            ]
        });
    }

    return trails;
}

// Rough elevation gain estimate: difference between highest and lowest of
// a few sampled points along the route. Not exact.
async function estimateElevationGain(samplePoints, distanceKm) {
    try {
        const locations = samplePoints.map(p => ({ latitude: p.lat, longitude: p.lon }));
        const response = await fetch(ELEVATION_URL, {
            method: 'POST',
            body: JSON.stringify({ locations }),
            headers: { 'Content-Type': 'application/json' }
        });

        if (!response.ok) throw new Error(`HTTP ${response.status}`);

        const data = await response.json();
        const elevations = data.results.map(r => r.elevation);
        return Math.round(Math.max(...elevations) - Math.min(...elevations));
    } catch (error) {
        console.log(`  (elevation lookup failed: ${error.message}, using distance-based estimate)`);
        // Rough terrain-based estimate: ~40m gain per km, with slight
        // randomness so trails of similar length don't look identical.
        const estimate = distanceKm * 40 * (0.8 + Math.random() * 0.4);
        return Math.round(estimate);
    }
}

const seed = async () => {
    let allTrails = [];

    for (const { name, box } of BOUNDING_BOXES) {
        console.log(`Querying Overpass API for ${name}...`);
        const osmData = await fetchOsmTrails(box);
        const trails = parseOsmData(osmData, name);
        console.log(`  Found ${trails.length} named hiking trails`);
        allTrails = allTrails.concat(trails);

        // Brief pause between regions 
        // Considerate use of a shared free service, and reduces the chance of hitting a rate limit mid-run.
        await new Promise(resolve => setTimeout(resolve, 2000));
    }

    allTrails = allTrails.slice(0, 80);

    console.log(`\nEstimating elevation gain for ${allTrails.length} trails (this takes a minute)...`);

    for (const trail of allTrails) {
        const elevationGainM = await estimateElevationGain(trail.samplePoints, trail.distanceKm);
        const difficulty = computeDifficulty(trail.distanceKm);
        const popularity = Math.floor(Math.random() * 60) + 30; // 30–90, no real popularity signal available

        await db.collection('trails').add({
            name: trail.name,
            region: trail.region,
            difficulty,
            distanceKm: trail.distanceKm,
            elevationGainM,
            latitude: trail.latitude,
            longitude: trail.longitude,
            popularity
        });

        console.log(`  Added: ${trail.name} (${trail.region}, ${trail.distanceKm}km, ${difficulty}, ~${elevationGainM}m gain)`);
    }

    console.log('\nDone seeding real trail data from OpenStreetMap.');
    process.exit(0);
};

seed().catch(err => {
    console.error(err);
    process.exit(1);
});
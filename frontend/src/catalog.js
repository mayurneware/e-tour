const image = name => `${import.meta.env.BASE_URL}destinations/${name}.jpg`;

const photo = name => ({ image: image(name), imageSmall: image(`${name}-small`) });

export const destinations = [
  { name: 'Goa', region: 'West coast', theme: 'Beach escape', ...photo('goa'), alt: 'Palm-lined beach on the coast of Goa' },
  { name: 'Manali', region: 'Himachal Pradesh', theme: 'Mountain getaway', ...photo('manali'), alt: 'Snow-covered Himalayan peaks above Manali' },
  { name: 'Jaipur', region: 'Rajasthan', theme: 'Heritage trail', ...photo('jaipur'), alt: 'The pink sandstone facade of Hawa Mahal in Jaipur' },
  { name: 'Kerala', region: 'South India', theme: 'Nature retreat', ...photo('kerala'), alt: 'Green tea estates in the hills of Munnar, Kerala' },
  { name: 'Coorg', region: 'Karnataka', theme: 'Nature retreat', ...photo('coorg'), alt: 'A waterfall surrounded by forest in Coorg' },
  { name: 'Udaipur', region: 'Rajasthan', theme: 'Heritage trail', ...photo('udaipur'), alt: 'Udaipur’s City Palace overlooking Lake Pichola' },
  { name: 'Darjeeling', region: 'West Bengal', theme: 'Mountain getaway', ...photo('darjeeling'), alt: 'Tea gardens in the hills of Darjeeling' },
  { name: 'Rishikesh', region: 'Uttarakhand', theme: 'Riverside escape', ...photo('rishikesh'), alt: 'The Ganges flowing through Rishikesh' },
  { name: 'Mysuru', region: 'Karnataka', theme: 'Heritage trail', ...photo('mysuru'), alt: 'Mysore Palace in Mysuru' },
  { name: 'Jaisalmer', region: 'Rajasthan', theme: 'Desert escape', ...photo('jaisalmer'), alt: 'The sandstone fort of Jaisalmer' },
  { name: 'Hampi', region: 'Karnataka', theme: 'Heritage trail', ...photo('hampi'), alt: 'The stone chariot at Hampi' },
];

const galleryScenes = {
  goa: ['Palolem shore', 'Old Goa church', 'Coastal fort', 'Sunset on the beach'],
  manali: ['Beas River', 'Snowy alpine valley', 'Old Manali village', 'Deodar forest'],
  jaipur: ['Amber Fort', 'Hawa Mahal', 'City Palace', 'Jal Mahal'],
  kerala: ['Alleppey houseboat', 'Munnar tea garden', 'Kochi fishing nets', 'Forest waterfall'],
  coorg: ['Coffee plantation', 'Abbey Falls', 'Misty hills', 'Forest river'],
  udaipur: ['Lake Pichola', 'City Palace', 'Old city alley', 'Lakeside ghats'],
  darjeeling: ['Tea gardens', 'Himalayan railway', 'Mountain sunrise', 'Hill town rooftops', 'Forest path', 'Tea estate cottages'],
  rishikesh: ['Ganges riverside', 'Suspension bridge', 'River valley', 'Woodland path', 'White-water landscape', 'Himalayan foothills'],
  mysuru: ['Mysore Palace', 'Palace at dusk', 'Chamundi Hills', 'Flower market', 'Palace courtyard', 'Karanji Lake'],
  jaisalmer: ['Jaisalmer Fort', 'Thar dunes', 'Sandstone haveli', 'Gadisar Lake', 'Old city lane', 'Desert sunset'],
  hampi: ['Stone chariot', 'Virupaksha Temple', 'Boulder landscape', 'Tungabhadra River', 'Pillared ruins', 'Sunset over the hills'],
};

export function galleryFor(name) {
  const destination = destinationFor(name);
  if (!destination) return [];
  const slug = destination.name.toLowerCase();
  const scenes = galleryScenes[slug].map((alt, index) => ({ src: image(`${slug}-${index + 1}`), alt }));
  return scenes.length === 4 ? [{ src: destination.image, alt: destination.alt }, ...scenes] : scenes;
}

const destinationByName = new Map(destinations.map(destination => [destination.name.toLowerCase(), destination]));

export function destinationFor(name) {
  return destinationByName.get(name.trim().toLowerCase());
}

const formatter = new Intl.NumberFormat('en-IN', {
  style: 'currency', currency: 'INR', minimumFractionDigits: 0, maximumFractionDigits: 2,
});

export const money = value => formatter.format(value);

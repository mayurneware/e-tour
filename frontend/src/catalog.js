const image = name => `${import.meta.env.BASE_URL}destinations/${name}.jpg`;

const photo = name => ({ image: image(name), imageSmall: image(`${name}-small`) });

export const destinations = [
  { name: 'Goa', region: 'West coast', theme: 'Beach escape', ...photo('goa'), alt: 'Palm-lined beach on the coast of Goa' },
  { name: 'Manali', region: 'Himachal Pradesh', theme: 'Mountain getaway', ...photo('manali'), alt: 'Snow-covered Himalayan peaks above Manali' },
  { name: 'Jaipur', region: 'Rajasthan', theme: 'Heritage trail', ...photo('jaipur'), alt: 'The pink sandstone facade of Hawa Mahal in Jaipur' },
  { name: 'Kerala', region: 'South India', theme: 'Nature retreat', ...photo('kerala'), alt: 'Green tea estates in the hills of Munnar, Kerala' },
  { name: 'Coorg', region: 'Karnataka', theme: 'Nature retreat', ...photo('coorg'), alt: 'A waterfall surrounded by forest in Coorg' },
  { name: 'Udaipur', region: 'Rajasthan', theme: 'Heritage trail', ...photo('udaipur'), alt: 'Udaipur’s City Palace overlooking Lake Pichola' },
];

const destinationByName = new Map(destinations.map(destination => [destination.name.toLowerCase(), destination]));

export function destinationFor(name) {
  return destinationByName.get(name.trim().toLowerCase());
}

const formatter = new Intl.NumberFormat('en-IN', {
  style: 'currency', currency: 'INR', minimumFractionDigits: 0, maximumFractionDigits: 2,
});

export const money = value => formatter.format(value);

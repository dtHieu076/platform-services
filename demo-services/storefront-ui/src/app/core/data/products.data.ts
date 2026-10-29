import { Product } from '../models';

function placeholder(color: string, label: string): string {
  const svg =
    `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 400 300">` +
    `<rect fill="${color}" width="400" height="300"/>` +
    `<text x="200" y="170" text-anchor="middle" font-family="Arial,sans-serif" ` +
    `font-size="28" font-weight="700" fill="white">${label}</text>` +
    `</svg>`;
  return `data:image/svg+xml;charset=UTF-8,${encodeURIComponent(svg)}`;
}

export const PRODUCTS: readonly Product[] = [
  {
    id: 'p-01',
    sku: 'SKU-A',
    name: 'Áo thun cotton',
    description: 'Áo thun cotton 100%, form rộng, thấm hút tốt',
    price: 2_000,
    imageUrl: '/images/Ao-phong-6635-mau-be.jpg',
    stock: 100,
  },
  {
    id: 'p-02',
    sku: 'SKU-B',
    name: 'Quần jeans',
    description: 'Quần jeans xanh, form suông, co giãn nhẹ',
    price: 10_000,
    imageUrl: '/images/quanJean.webp',
    stock: 50,
  },
  {
    id: 'p-03',
    sku: 'SKU-C',
    name: 'Giày sneaker',
    description: 'Giày sneaker trắng, đế cao su, đệm êm',
    price: 20_000,
    imageUrl: '/images/giay.jpg',
    stock: 30,
  },
  {
    id: 'p-04',
    sku: 'SKU-D',
    name: 'Balo laptop',
    description: 'Balo chống nước, ngăn laptop 15 inch',
    price: 30_000,
    imageUrl: '/images/images.jfif',
    stock: 20,
  },
  {
    id: 'p-05',
    sku: 'SKU-E',
    name: 'Mũ lưỡi trai',
    description: 'Mũ lưỡi trai cotton, unisex',
    price: 2_000,
    imageUrl: '/images/non.jpg',
    stock: 200,
  },
  {
    id: 'p-06',
    sku: 'SKU-F',
    name: 'Tai nghe Bluetooth',
    description: 'Tai nghe không dây, pin 20h',
    price: 2_000,
    imageUrl: '/images/tainghe.webp',
    stock: 5,
  },
];

export function findProduct(id: string): Product | undefined {
  return PRODUCTS.find((p) => p.id === id);
}
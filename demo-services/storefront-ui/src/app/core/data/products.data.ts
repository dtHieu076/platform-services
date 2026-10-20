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
    imageUrl: placeholder('#6366f1', 'Áo thun'),
    stock: 100,
  },
  {
    id: 'p-02',
    sku: 'SKU-B',
    name: 'Quần jeans',
    description: 'Quần jeans xanh, form suông, co giãn nhẹ',
    price: 2_000,
    imageUrl: placeholder('#8b5cf6', 'Jeans'),
    stock: 50,
  },
  {
    id: 'p-03',
    sku: 'SKU-C',
    name: 'Giày sneaker',
    description: 'Giày sneaker trắng, đế cao su, đệm êm',
    price: 2_000,
    imageUrl: placeholder('#0ea5e9', 'Sneaker'),
    stock: 30,
  },
  {
    id: 'p-04',
    sku: 'SKU-D',
    name: 'Balo laptop',
    description: 'Balo chống nước, ngăn laptop 15 inch',
    price: 2_000,
    imageUrl: placeholder('#10b981', 'Balo'),
    stock: 20,
  },
  {
    id: 'p-05',
    sku: 'SKU-E',
    name: 'Mũ lưỡi trai',
    description: 'Mũ lưỡi trai cotton, unisex',
    price: 2_000,
    imageUrl: placeholder('#f59e0b', 'Mũ'),
    stock: 200,
  },
  {
    id: 'p-06',
    sku: 'SKU-F',
    name: 'Tai nghe Bluetooth',
    description: 'Tai nghe không dây, pin 20h — test nhánh FRAUD_FAIL (>10tr)',
    price: 2_000,
    imageUrl: placeholder('#ef4444', 'Tai nghe'),
    stock: 5,
  },
  {
    id: 'p-07',
    sku: 'SKU-Z',
    name: 'Sản phẩm hiếm',
    description: 'Sản phẩm giới hạn — test nhánh OUT_OF_STOCK',
    price: 2_000,
    imageUrl: placeholder('#6b7280', 'Hiếm'),
    stock: 1,
  },
];

export function findProduct(id: string): Product | undefined {
  return PRODUCTS.find((p) => p.id === id);
}
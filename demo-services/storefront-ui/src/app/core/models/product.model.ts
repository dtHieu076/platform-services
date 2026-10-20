export interface Product {
  readonly id: string;
  readonly sku: string;
  readonly name: string;
  readonly description: string;
  readonly price: number;      // VND
  readonly imageUrl: string;
  readonly stock: number;
}
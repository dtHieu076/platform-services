using System.Collections.Concurrent;
using HelloApi.Models;

namespace HelloApi.Repositories;

public class InMemoryProductRepository : IProductRepository
{
    private readonly ConcurrentDictionary<Guid, Product> _store = new();

    public Task<IReadOnlyList<Product>> GetAllAsync(CancellationToken ct = default)
    {
        IReadOnlyList<Product> list = _store.Values.ToList();
        return Task.FromResult(list);
    }

    public Task<Product?> GetByIdAsync(Guid id, CancellationToken ct = default)
    {
        _store.TryGetValue(id, out var product);
        return Task.FromResult(product);
    }

    public Task<Product> AddAsync(Product product, CancellationToken ct = default)
    {
        _store[product.Id] = product;
        return Task.FromResult(product);
    }

    public Task<bool> UpdateAsync(Product product, CancellationToken ct = default)
    {
        if (!_store.ContainsKey(product.Id)) return Task.FromResult(false);
        _store[product.Id] = product;
        return Task.FromResult(true);
    }

    public Task<bool> DeleteAsync(Guid id, CancellationToken ct = default)
    {
        return Task.FromResult(_store.TryRemove(id, out _));
    }
}
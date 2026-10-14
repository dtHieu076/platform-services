using System.ComponentModel.DataAnnotations;

namespace HelloApi.Dtos.Requests;

public class CreateProductRequest
{
    [Required(ErrorMessage = "Name là bắt buộc")]
    [StringLength(200, MinimumLength = 1)]
    public string Name { get; set; } = string.Empty;

    [Range(0.01, 1_000_000, ErrorMessage = "Price phải từ 0.01 đến 1,000,000")]
    public decimal Price { get; set; }

    [Range(0, int.MaxValue)]
    public int Stock { get; set; }
}
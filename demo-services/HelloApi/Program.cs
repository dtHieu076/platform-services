using HelloApi.Extensions;

var builder = WebApplication.CreateBuilder(args);

// === Đăng ký services ===
builder.Services.AddControllers();
builder.Services.AddOpenApi();

// Feature registration — gom trong extension method
builder.Services.AddProductFeature();

// === Build app ===
var app = builder.Build();

// === Pipeline ===
if (app.Environment.IsDevelopment())
{
    app.MapOpenApi();
}

app.UseHttpsRedirection();
app.MapControllers(); 

app.Run();

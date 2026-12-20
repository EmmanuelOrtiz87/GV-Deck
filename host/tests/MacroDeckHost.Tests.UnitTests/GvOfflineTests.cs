using Microsoft.Extensions.DependencyInjection;
using Microsoft.Extensions.Options;
using Microsoft.Extensions.Http;

namespace MacroDeckHost.Tests.UnitTests;

public sealed class GvOfflineTests
{
    [Test]
    public async Task LegacyClientsReturnUnavailableWithoutCallingTransport()
    {
        var services = new ServiceCollection();
        Startup.RegisterLocalEdition(services);
        using var provider = services.BuildServiceProvider();
        var names = provider.GetServices<IConfigureOptions<HttpClientFactoryOptions>>()
            .OfType<ConfigureNamedOptions<HttpClientFactoryOptions>>()
            .Select(option => option.Name).Where(name => !string.IsNullOrEmpty(name)).Distinct().ToArray();
        Assert.That(names, Has.Length.EqualTo(6));
        foreach (var name in names)
        {
            using var client = provider.GetRequiredService<IHttpClientFactory>().CreateClient(name!);
            using var result = await client.GetAsync("https://example.invalid/");
            Assert.That((int)result.StatusCode, Is.EqualTo(503));
        }
    }
}

using MacroDeckHost.Application.Configuration;
using MacroDeck.Sdk.Companion;
using MacroDeckHost.Auth;
using MacroDeckHost.Integrations;
using Microsoft.AspNetCore.Mvc;

namespace MacroDeckHost.Api.Controllers;

[ApiController]
[Route("api/gv-phone")]
public sealed class GvPhoneController(CompanionDeviceRegistry registry) : ControllerBase
{
    // Only the desktop process on the private listener. Never accept a browser cookie alone.
    private bool Desktop => LoopbackSecret.MatchesHeader(Request.Headers[LoopbackSecret.HeaderName].ToString())
        && LoopbackConnection.IsTrusted(HttpContext);

    private KeyValuePair<Guid, CompanionDeviceState>[] Phones() => registry.ConnectedStates()
        .Where(p => p.Value is { Model: "GV Deck", Platform: "Android" }).Take(2).ToArray();

    [HttpGet("history")]
    [ResponseCache(NoStore = true, Location = ResponseCacheLocation.None)]
    public IActionResult History() => Desktop
        ? Ok(MacroDeckHost.Application.Actions.DeckActivityLog.Read()) : Forbid();

    [HttpGet]
    public IActionResult Read()
    {
        if (!Desktop) return Forbid();
        var phones = Phones();
        if (phones.Length != 1) return Ok(new { connected = false });
        var (id, state) = phones[0];
        return Ok(new { connected = true, id, state.BatteryLevelPercent, state.IsCharging,
            state.Orientation, state.ScreenBrightnessPercent });
    }

    [HttpPost("{id:guid}/{operation}")]
    public async Task<IActionResult> Send(Guid id, string operation, CancellationToken ct)
    {
        if (!Desktop) return Forbid();
        var phones = Phones();
        if (phones.Length != 1 || phones[0].Key != id) return Conflict();
        var command = operation switch
        {
            "vibrate" => CompanionDeviceCommand.Vibrate,
            "portrait" or "landscape" or "automatic" => CompanionDeviceCommand.SetOrientation(operation),
            "25" or "50" or "75" or "100" => CompanionDeviceCommand.SetBrightness(int.Parse(operation,
                System.Globalization.CultureInfo.InvariantCulture)),
            _ => null
        };
        if (command is null) return BadRequest();
        return await registry.SendAsync(id, command, ct) ? Accepted() : Conflict();
    }
}

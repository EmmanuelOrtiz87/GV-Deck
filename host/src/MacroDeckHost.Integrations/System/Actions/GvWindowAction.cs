using System.Globalization;
using System.Runtime.InteropServices;

using MacroDeck.Localization;
using MacroDeck.Sdk;
using MacroDeck.Sdk.Actions;

namespace MacroDeckHost.Integrations.System.Actions;

// Only sends a system command to the foreground window. Never terminates a process.
internal sealed class GvWindowAction(string operation, string es, string en, string pt, Func<bool>? test = null)
    : IActionDefinition, IActionExecutor
{
    public string Id => "gv-window-" + operation;
    public LocalizedText Name => LocalizedText.FromLiteral(CultureInfo.CurrentUICulture.TwoLetterISOLanguageName switch
    {
        "es" => es, "pt" => pt, _ => en
    });
    public LocalizedText Description => Name;
    public IReadOnlyList<ActionParameter> Parameters => [];
    public MacroDeckPlatform Platforms => MacroDeckPlatform.Windows;
    public ActionRiskCategory RiskCategory => operation == "close" ? ActionRiskCategory.Programs : ActionRiskCategory.Input;
    public IActionExecutor CreateExecutor() => this;

    public Task<ActionResult> ExecuteAsync(ActionExecutionContext context)
    {
        context.CancellationToken.ThrowIfCancellationRequested();
        bool ok = test?.Invoke() ?? Send();
        return Task.FromResult(ok ? ActionResult.Success() :
            ActionResult.Failed(ActionErrorCodes.ProviderError, Name));
    }

    private bool Send()
    {
        if (!OperatingSystem.IsWindows()) return false;
        if (operation is "next" or "previous") return GvWindowCycle.Move(operation == "previous");
        var target = GetForegroundWindow();
        if (target == 0 || target == GetShellWindow() || !IsWindowVisible(target)) return false;
        var name = new char[256];
        int size = GetClassNameW(target, name, name.Length);
        if (size == 0 ||
            new string(name, 0, size) is "Progman" or "WorkerW" or "Shell_TrayWnd" or "Shell_SecondaryTrayWnd") return false;
        if (operation == "close" && !GvWindowTarget.Matches(target)) return false;
        uint command = operation switch
        {
            "minimize" => 0xF020,
            "maximize" => 0xF030,
            "close" => 0xF060,
            _ => 0
        };
        return command != 0 && target == GetForegroundWindow() && PostMessageW(target, 0x0112, command, 0);
    }

    [DllImport("user32.dll")] private static extern nint GetForegroundWindow();
    [DllImport("user32.dll")] private static extern nint GetShellWindow();
    [DllImport("user32.dll")] private static extern bool IsWindowVisible(nint target);
    [DllImport("user32.dll", CharSet = CharSet.Unicode, ExactSpelling = true)]
    private static extern int GetClassNameW(nint target, [Out] char[] name, int length);
    [DllImport("user32.dll")] private static extern bool PostMessageW(nint target, uint msg, nuint command, nint data);
}

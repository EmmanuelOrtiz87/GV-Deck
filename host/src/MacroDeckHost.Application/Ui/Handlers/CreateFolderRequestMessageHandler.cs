using MacroDeck.Localization;
using MacroDeck.Sdk.Actions;
using MacroDeckHost.Application.Integrations;
using MacroDeckHost.Application.Widgets;
using MacroDeckHost.Application.Services;
using MacroDeckHost.Application.Ui.Transport;
using MacroDeckHost.Application.Ui.Transport.Messages;
using MacroDeckHost.Application.Ui.Transport.Messages.Folders;
using MacroDeckHost.Domain.Enums;
using MacroDeckHost.Localization;
using MacroDeckHost.Application.Variables.Colors;

namespace MacroDeckHost.Application.Ui.Handlers;

public class CreateFolderRequestMessageHandler : IUiTransportMessageHandler<CreateFolderRequest, CreateFolderResponse>
{
	private readonly IFolderService _folderService;
	private readonly IColorReferenceResolver _colors;

	private readonly IIntegrationRegistry _integrations;
	private readonly IAppPreferenceService _preferences;
	private readonly ILocalizationResolver _localization;

	public CreateFolderRequestMessageHandler(IFolderService folderService, IColorReferenceResolver colors,
		IIntegrationRegistry integrations, IAppPreferenceService preferences, ILocalizationResolver localization)
	{
		_integrations = integrations;
		_preferences = preferences;
		_localization = localization;
		_colors = colors;
		_folderService = folderService;
	}

	public async ValueTask<CreateFolderResponse> Handle(
		CreateFolderRequest request,
		CancellationToken cancellationToken)
	{
		if (!Guid.TryParse(request.ProfileId, out var profileId))
		{
			return new CreateFolderResponse
			{
				Success = false,
				Error = new TransportError
				{
					Code = nameof(FolderError.ValidationError),
					Message = AppStrings.Errors.Folders.ProfileIdRequired()
				}
			};
		}

		Guid? parentId = string.IsNullOrEmpty(request.ParentId) ? null : Guid.Parse(request.ParentId);

		string[]? buttons = null;
		if (request.StarterTemplate is { } template)
		{
			const string keyboard = "app.macro-deck.keyboard";
			var action = _integrations.Integrations
				.Where(i => i.Id == keyboard && _integrations.GetOrigin(i.Id) == IntegrationOrigin.BuiltIn)
				.SelectMany(i => i.Actions)
				.FirstOrDefault(a => a.Id == "press-key" && a.RunsHere());
			var keys = StarterKeys(template);
			if (action is null || !_integrations.IsEnabled(keyboard) || keys.Length == 0)
			{
				return new CreateFolderResponse
				{
					Success = false,
					Error = new TransportError { Code = nameof(FolderError.ValidationError),
						Message = AppStrings.Errors.Folder.CreateFailed() }
				};
			}

			var culture = (await _preferences.GetLocalization()).Culture;
			buttons = keys.Select(key => BuildButton(key, action, _localization, culture)).ToArray();
		}

		var result = await _folderService.Create(profileId,
			request.Name,
			parentId,
			request.FolderViewId,
			request.FolderViewConfiguration,
			buttons);

		var response = new CreateFolderResponse { Success = result.Success };

		if (result.Success)
		{
			response.Folder = FolderDtoMapper.MapToDto(result.Data!, _colors);
		}
		else
		{
			response.Error = new TransportError
			{
				Code = result.Error.ToString()!,
				Message = result.ErrorMessage ?? string.Empty
			};
		}

		return response;
	}

	internal static string[] StarterKeys(string template) => template switch
	{
		"edit" => ["Ctrl+C", "Ctrl+V", "Ctrl+Z"],
		"browser" => ["Ctrl+L", "Ctrl+T", "Ctrl+Shift+T"],
		"code" => ["Ctrl+P", "Ctrl+Shift+P", "Ctrl+Shift+F"],
		"media" => ["MediaTrackPrevious", "MediaPlayPause", "MediaTrackNext"],
		_ => []
	};

	internal static string BuildButton(string shortcut, IActionDefinition action,
		ILocalizationResolver localization, string? culture)
	{
		var parts = shortcut.Split('+');
		var combo = System.Text.Json.JsonSerializer.Serialize(new { modifiers = parts[..^1], key = parts[^1] });
		var label = shortcut switch
		{
			"MediaTrackPrevious" => "⏮", "MediaPlayPause" => "⏯", "MediaTrackNext" => "⏭", _ => shortcut
		};
		return LaunchApplicationButtonJson.Build("app.macro-deck.keyboard", action,
			new Dictionary<string, string> { ["combo"] = combo }, label, null, localization, culture);
	}
}

using System.Net;
using System.Net.NetworkInformation;
using System.Security.Cryptography.X509Certificates;
using MacroDeckHost.Application.Configuration;
using MacroDeckHost.Application.Network.Tls;
using MacroDeckHost.Application.Usb;
using MacroDeckHost.Auth;
using Microsoft.AspNetCore.Server.Kestrel.Core;
using Serilog;

namespace MacroDeckHost;

internal sealed class HostListenerPlan
{
	private HostListenerPlan(
		PublicEndpointSet endpoints,
		int loopbackPort,
		X509Certificate2? certificate,
		BridgedConnections bridgedConnections)
	{
		Endpoints = endpoints;
		LoopbackPort = loopbackPort;
		CertificateHolder = new PublicTlsCertificateHolder(certificate);
		BridgedConnections = bridgedConnections;
	}

	internal BridgedConnections BridgedConnections { get; }

	internal PublicEndpointSet Endpoints { get; }

	internal IPublicTlsCertificateHolder CertificateHolder { get; }

	internal int LoopbackPort { get; }

	internal bool PublicListenerAvailable => Endpoints.HasPublicListener;

	internal static HostListenerPlan Create(
		PublicEndpointSet requested,
		int loopbackPort,
		X509Certificate2? certificate = null,
		Func<int, PublicListenerProbeResult>? probe = null,
		BridgedConnections? bridgedConnections = null)
	{
		var effectiveProbe = probe ?? PublicListenerProbe.Probe;
		var effective = requested;

		if (requested.HttpsPort is { } httpsPort)
		{
			if (certificate is null)
			{
				Log.Warning("HTTPS is enabled but no usable certificate is available, so the HTTPS listener on "
					+ "port {HttpsPort} is not opened. Configure a certificate in Settings > Network.",
					httpsPort);
				effective = effective.WithoutHttps();
			}
			else if (!TryOpen(httpsPort, "HTTPS", effectiveProbe))
			{
				effective = effective.WithoutHttps();
			}
		}

		if (requested.HttpPort is { } httpPort && !TryOpen(httpPort, "HTTP", effectiveProbe))
		{
			effective = effective.WithoutHttp();
		}

		return new HostListenerPlan(effective,
			loopbackPort,
			certificate,
			bridgedConnections ?? new BridgedConnections(TimeProvider.System));
	}

	internal void Apply(KestrelServerOptions options)
	{
		var address = IPAddress.Loopback;
		if (Endpoints.HttpPort is { } httpPort)
		{
			options.Listen(address, httpPort, listen => listen.UseBridgedConnectionStamp(BridgedConnections));
		}

		if (Endpoints.HttpsPort is { } httpsPort)
		{
			// Whether the listener opens at all is still decided eagerly in Create, so a certificate that
			// cannot be loaded costs the listener rather than every handshake after the port bound. The
			// selector exists only so a renewed certificate replaces a working one without a restart.
			var dynamicWifi = httpsPort == 8294 && Environment.GetEnvironmentVariable("GVDECK_WIFI") == "1";
			options.Listen(dynamicWifi ? IPAddress.Any : address, httpsPort, listen =>
			{
				if (dynamicWifi)
				{
					listen.Use(next => connection =>
						connection.LocalEndPoint is IPEndPoint local &&
						connection.RemoteEndPoint is IPEndPoint remote &&
						AllowedRoute(local.Address, remote.Address)
							? next(connection) : Task.CompletedTask);
				}

				listen.UseHttps(https => https.ServerCertificateSelector = (_, _) => CertificateHolder.Current);
			});
		}

		options.Listen(IPAddress.Loopback, LoopbackPort);
	}

	internal static bool AllowedRoute(IPAddress local, IPAddress peer)
	{
		if (IPAddress.IsLoopback(local))
		{
			return IPAddress.IsLoopback(peer);
		}

		if (!IsPrivateAddress(local) || !IsPrivateAddress(peer))
		{
			return false;
		}

		return NetworkInterface.GetAllNetworkInterfaces().Any(adapter =>
			adapter.NetworkInterfaceType == NetworkInterfaceType.Wireless80211 &&
			adapter.OperationalStatus == OperationalStatus.Up &&
			adapter.GetIPProperties().UnicastAddresses.Any(ip =>
				ip.Address.Equals(local) && ip.PrefixLength > 0 &&
				local.GetAddressBytes().Zip(peer.GetAddressBytes(), (a, b) => a ^ b)
					.Zip(ip.IPv4Mask.GetAddressBytes(), (diff, mask) => diff & mask).All(value => value == 0)));
	}

	internal static bool IsPrivateAddress(IPAddress address)
	{
		return address.GetAddressBytes() is [10, _, _, _] or [192, 168, _, _] or [172, >= 16 and <= 31, _, _];
	}

	private static bool TryOpen(int port, string protocol, Func<int, PublicListenerProbeResult> probe)
	{
		var result = probe(port);
		if (result.CanBind)
		{
			return true;
		}

		Log.Warning("The public {Protocol} listener on port {Port} could not be opened "
			+ "({SocketError}, native error {NativeErrorCode}). Macro Deck continues without it; "
			+ "choose a different port in Settings > Network.",
			protocol,
			port,
			result.Error,
			result.NativeErrorCode);

		return false;
	}
}

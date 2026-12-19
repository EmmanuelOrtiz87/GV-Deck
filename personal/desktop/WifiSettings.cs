using System.Net;
using System.Net.NetworkInformation;
using System.Text.Json;

internal sealed partial class Desktop
{
    static bool PrivateLan(IPAddress address) =>
        address.GetAddressBytes() is [10,_,_,_] or [192,168,_,_] or [172,>=16 and <=31,_,_];

    static void ConfigureWifi(Form owner)
    {
        using var dialog = Dialog("Configurar Wi-Fi", 490, 438);
        var layout = new TableLayoutPanel { Dock = DockStyle.Fill, ColumnCount = 1, RowCount = 8 };
        foreach (int height in new[]{40,40,42,40,45,65,55,55})
            layout.RowStyles.Add(new RowStyle(SizeType.Absolute,height));
        var addresses = new ComboBox { Dock=DockStyle.Fill, DropDownStyle=ComboBoxStyle.DropDownList };
        var phoneIp = new TextBox { Dock=DockStyle.Fill, PlaceholderText="192.168.1.25", MaxLength=15 };
        var hint = Line("Usá la IP que figura en los ajustes Wi-Fi de Android. Solo ese teléfono podrá iniciar la vinculación.",10,Muted);
        layout.Controls.Add(Line("Dirección Wi-Fi de la PC",11,Ink));
        layout.Controls.Add(addresses);
        layout.Controls.Add(Line("Dirección IPv4 del teléfono",11,Ink));
        layout.Controls.Add(phoneIp);
        layout.Controls.Add(Line("Los dos equipos deben estar en la misma red.",10,Muted));
        layout.Controls.Add(hint);
        var save = ActionButton("Guardar y reiniciar después",true);
        var disable = ActionButton("Desactivar Wi-Fi");
        layout.Controls.Add(save);
        layout.Controls.Add(disable);
        dialog.Controls.Add(layout);
        var dir = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),"GVDeck");
        var path = Path.Combine(dir,"wifi.json");
        try {
            foreach(var nic in NetworkInterface.GetAllNetworkInterfaces().Where(n =>
                n.NetworkInterfaceType==NetworkInterfaceType.Wireless80211 && n.OperationalStatus==OperationalStatus.Up))
                foreach(var ip in nic.GetIPProperties().UnicastAddresses.Where(ip=>PrivateLan(ip.Address)))
                    addresses.Items.Add(ip.Address.ToString());
            if(addresses.Items.Count>0) addresses.SelectedIndex=0;
            else { save.Enabled=false; hint.Text="Conectá la PC a una red Wi-Fi privada y volvé a abrir esta ventana."; }
            if(File.Exists(path)){
                var old=JsonSerializer.Deserialize<JsonElement>(File.ReadAllText(path));
                if(old.TryGetProperty("phone",out var prior)) phoneIp.Text=prior.GetString();
                if(old.TryGetProperty("pc",out var pc) && pc.GetString() is string addr && addresses.Items.Contains(addr))
                    addresses.SelectedItem=addr;
            }
        } catch(Exception e) when(e is IOException or UnauthorizedAccessException or NetworkInformationException or JsonException or InvalidOperationException){
            hint.Text="No se pudo leer la configuración. Revisá los datos antes de guardar.";
        }
        void Persist(bool enable){
            string? pc=addresses.SelectedItem as string;
            string mobile=phoneIp.Text.Trim();
            if(enable && (pc==null || !IPAddress.TryParse(mobile,out var ip) || !PrivateLan(ip) || ip.ToString()!=mobile || mobile==pc)){
                hint.Text="Ingresá la IPv4 privada del teléfono, distinta de la PC.";
                phoneIp.Focus();
                return;
            }
            try {
                Directory.CreateDirectory(dir);
                string temp=Path.Combine(dir,Path.GetRandomFileName());
                File.WriteAllText(temp, JsonSerializer.Serialize(new {pc=enable ? pc : "", phone=enable ? mobile : ""}));
                File.Move(temp,path,true);
                MessageBox.Show(dialog,"Elegí Ayuda → Salir de GV Deck y volvé a abrirlo para aplicar el cambio. Después elegí Vincular teléfono.","GV Deck");
                dialog.Close();
                owner.Close();
            } catch(Exception e) when(e is IOException or UnauthorizedAccessException){
                hint.Text="No se pudo guardar. Revisá los permisos de la carpeta GVDeck.";
            }
        }
        save.Click+=(_,_)=>Persist(true);
        disable.Click+=(_,_)=>Persist(false);
        dialog.ShowDialog(owner);
    }
}

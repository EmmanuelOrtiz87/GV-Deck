internal sealed partial class Desktop
{
    static readonly string[] Symbols = ["▶","Ⅱ","■","●","♪","◆"];

    void ShowDesign()
    {
        using var window = new Form {
            Text = "GV Deck · Diseño del panel", Icon = Icon, BackColor = Canvas,
            ForeColor = Ink, AutoScaleMode = AutoScaleMode.Dpi, AutoScaleDimensions = new SizeF(96,96),
            ClientSize = new Size(668, 466), FormBorderStyle = FormBorderStyle.FixedDialog,
            MaximizeBox = false, MinimizeBox = false, StartPosition = FormStartPosition.CenterParent
        };
        var preview = new Panel { Bounds = new Rectangle(24,24,268,416), AccessibleName = "Vista previa ilustrativa" };
        window.Controls.Add(preview);
        Label Caption(string text,int y,int h=24) {
            var label = Line(text, 10, Ink);
            label.Dock = DockStyle.None;
            label.SetBounds(320,y,326,h);
            window.Controls.Add(label);
            return label;
        }
        ComboBox Choice(string label, int y, params string[] items) {
            Caption(label,y);
            var box = new ComboBox {
                DropDownStyle = ComboBoxStyle.DropDownList, AccessibleName = label,
                Font = new Font("Segoe UI", 11), Bounds = new Rectangle(320,y+26,320,32)
            };
            box.Items.AddRange(items);
            box.SelectedIndex = 0;
            window.Controls.Add(box);
            return box;
        }
        var profile = Choice("Biblioteca",22,"Personalizado","Desarrollo","Productividad","Reuniones","Entretenimiento");
        var theme = Choice("Tema",94,"Pulso","Aqua","Ocaso","Luz");
        var cols = Choice("Columnas",166,"Auto","3","4","5","6");
        var motion = Choice("Movimiento",238,"Zoom","Deslizar","Sin movimiento");
        int[] presets = [151,40,332,230];
        int[] counts = [0,3,4,5,6];
        var note = Caption("Android → Diseño del panel · Wi-Fi → Traer de Windows → Aplicar.",306,66);
        note.ForeColor = Muted;
        var share = ActionButton("Compartir con Android",true);
        share.Location = new Point(320,384);
        window.Controls.Add(share);
        var file = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),"GVDeck","design.v1");
        bool selecting = false;
        int Code() => theme.SelectedIndex * 100 + counts[cols.SelectedIndex] * 10 + motion.SelectedIndex;
        void SelectCode(int code) {
            if (code < 0 || code >= 400 || !counts.Contains(code/10%10) || code%10 > 2) return;
            selecting = true;
            theme.SelectedIndex = code/100;
            cols.SelectedIndex = Array.IndexOf(counts,code/10%10);
            motion.SelectedIndex = code%10;
            profile.SelectedIndex = Array.IndexOf(presets,code)+1;
            selecting = false;
            preview.Invalidate();
        }
        profile.SelectedIndexChanged += (_,_) => {
            if (!selecting && profile.SelectedIndex > 0) SelectCode(presets[profile.SelectedIndex-1]);
        };
        foreach (var choice in new[]{theme,cols,motion}) choice.SelectedIndexChanged += (_,_) => {
            if (!selecting) SelectCode(Code());
            note.Text = "Vista previa · Las columnas se ajustan al ancho disponible en Android.";
        };
        try {
            if (File.Exists(file) && new FileInfo(file).Length <= 3 && int.TryParse(File.ReadAllText(file),out int value))
                SelectCode(value);
        } catch(Exception e) when (e is IOException or UnauthorizedAccessException) {
            note.Text = "No se pudo leer el diseño compartido.";
        }
        share.Click += (_,_) => {
            try {
                Directory.CreateDirectory(Path.GetDirectoryName(file)!);
                File.WriteAllText(file+".tmp",Code().ToString(System.Globalization.CultureInfo.InvariantCulture));
                File.Move(file+".tmp",file,true);
                note.Text = "Android → Diseño del panel · Wi-Fi → Traer de Windows → Aplicar.";
                note.ForeColor = Cyan;
            } catch(Exception e) when (e is IOException or UnauthorizedAccessException) {
                note.Text = "No se pudo guardar. Revisá los permisos de la carpeta GVDeck.";
                note.ForeColor = Alert;
            }
        };
        preview.Paint += (_,e) => {
            int[] backgrounds = [0x0c0d1c,0x061b23,0x200e22,0xedf3ff];
            int[] tiles = [0x332951,0x124957,0x672946,0x536985];
            int[] accents = [0x80edff,0x73f7df,0xffb292,0x135d77];
            int index = theme.SelectedIndex;
            Color Solid(int rgb) => Color.FromArgb(rgb | unchecked((int)0xff000000));
            var g = e.Graphics;
            g.SmoothingMode = System.Drawing.Drawing2D.SmoothingMode.AntiAlias;
            g.ScaleTransform(preview.Width/268f,preview.Height/416f);
            using var frame = new SolidBrush(Solid(backgrounds[index]));
            using var tile = new SolidBrush(Solid(tiles[index]));
            using var accent = new SolidBrush(Solid(accents[index]));
            using var face = new Font("Segoe UI Semibold",18,GraphicsUnit.Pixel);
            using var small = new Font("Segoe UI",13,GraphicsUnit.Pixel);
            using var center = new StringFormat { Alignment = StringAlignment.Center, LineAlignment = StringAlignment.Center };
            g.FillRoundedRectangle(frame,new Rectangle(0,0,268,416),new Size(26,26));
            g.DrawString("GV Deck   /   "+theme.Text,face,accent,18,28);
            int n = counts[cols.SelectedIndex];
            if (n == 0) n = 3;
            int side = 240/n;
            for (int i=0; i<n*(270/side); i++) {
                var rect = new Rectangle(17+i%n*side,86+i/n*side,side-6,side-6);
                g.FillRoundedRectangle(tile,rect,new Size(10,10));
                g.DrawString(Symbols[i%6],face,index==3 ? Brushes.White : accent,rect,center);
            }
            g.DrawString("Muestra   /   "+motion.Text,small,accent,18,372);
        };
        window.ShowDialog(this);
    }
}

using System.Windows;
using System.Windows.Controls;
using System.Windows.Controls.Primitives;
using System.Windows.Data;
using System.Windows.Media;

namespace SOPRWG.App;

internal sealed class DeskTheme
{
    public DeskTheme(bool light, int palette = 0)
    {
        Canvas = Paint(light ? "#F3F6FB" : "#070817");
        Rail = Paint(light ? "#FFFFFF" : "#0D0B22");
        Panel = Paint(light ? "#FFFFFF" : "#12122B");
        Inset = Paint(light ? "#F7F9FD" : "#09091E");
        Surface = Paint(light ? "#E9F1FF" : "#252049");
        Ink = Paint(light ? "#142747" : "#F6F4FF");
        Muted = Paint(light ? "#536581" : "#B8B8DD");
        Line = Paint(light ? "#D9E2EF" : "#413568");
        Accent = Paint(light ? "#1251BE" : palette switch { 1 => "#FF73D9", 2 => "#47FFAC", _ => "#32F5FF" });
        Action = Paint(light ? "#155ADC" : "#6834D8");
        Alert = Paint(light ? "#A63123" : "#FFB0A3");
        Warning = Paint(light ? "#855600" : "#F3CC73");
        OnAction = Brushes.White;
        Hero = new LinearGradientBrush(((SolidColorBrush)Panel).Color,
            ((SolidColorBrush)Paint(light ? "#DEEDFF" : "#351550")).Color, new Point(0, .35), new Point(1, .7));
        Primary = ButtonStyle(Action,
            Paint(light ? "#124CC6" : "#8343EE"), Paint(light ? "#113FA0" : "#5021AA"), Action, OnAction);
        ConnectAction = ButtonStyle(new LinearGradientBrush(Color.FromRgb(64, 55, 215), Color.FromRgb(167, 24, 164), 12),
            Paint("#6E35DE"), Paint("#5521AD"), Brushes.Transparent, OnAction, 28);
        DisconnectAction = ButtonStyle(new LinearGradientBrush(Color.FromRgb(194, 47, 76), Color.FromRgb(168, 32, 63), 12),
            Paint("#B42042"), Paint("#941939"), Brushes.Transparent, OnAction, 28);
        Secondary = ButtonStyle(Surface, Paint(light ? "#DCE9FF" : "#363065"), Inset, Line, Ink);
        Navigation = ButtonStyle(Brushes.Transparent, Surface, Inset, Brushes.Transparent, Muted);
        SelectedNavigation = ButtonStyle(Surface, Paint(light ? "#DCE9FF" : "#363065"), Inset, Line, Accent);
        Choice = ChoiceStyle();
        List = ListStyle();
        ListItem = ListItemStyle();
        TextInput = InputStyle();
        Toggle = ToggleStyle();
    }

    public Brush Canvas { get; }
    public Brush Rail { get; }
    public Brush Panel { get; }
    public Brush Inset { get; }
    public Brush Surface { get; }
    public Brush Ink { get; }
    public Brush Muted { get; }
    public Brush Line { get; }
    public Brush Accent { get; }
    public Brush Action { get; }
    public Brush Alert { get; }
    public Brush Warning { get; }
    public Brush OnAction { get; }
    public Brush Hero { get; }
    public Style Primary { get; }
    public Style ConnectAction { get; }
    public Style DisconnectAction { get; }
    public Style Secondary { get; }
    public Style Navigation { get; }
    public Style SelectedNavigation { get; }
    public Style Choice { get; }
    public Style List { get; }
    public Style ListItem { get; }
    public Style TextInput { get; }
    public Style Toggle { get; }

    private static Brush Paint(string hex)
    {
        var brush = new SolidColorBrush((Color)ColorConverter.ConvertFromString(hex));
        brush.Freeze();
        return brush;
    }

    private Style ButtonStyle(Brush normal, Brush hover, Brush pressed, Brush border, Brush text, double radius = DeskTokens.ControlRadius)
    {
        var style = new Style(typeof(Button));
        style.Setters.Add(new Setter(Control.BackgroundProperty, normal));
        style.Setters.Add(new Setter(Control.BorderBrushProperty, border));
        style.Setters.Add(new Setter(Control.ForegroundProperty, text));
        var template = ContentTemplate(typeof(Button), radius);
        Trigger(template, UIElement.IsMouseOverProperty, true, Border.BackgroundProperty, hover);
        Trigger(template, ButtonBase.IsPressedProperty, true, Border.BackgroundProperty, pressed);
        Decorate(template);
        style.Setters.Add(new Setter(Control.TemplateProperty, template));
        return style;
    }

    private Style ChoiceStyle()
    {
        var style = new Style(typeof(RadioButton));
        var template = ContentTemplate(typeof(RadioButton), radius: DeskTokens.ControlRadius);
        Trigger(template, UIElement.IsMouseOverProperty, true, Border.BackgroundProperty, Surface);
        Trigger(template, ToggleButton.IsCheckedProperty, true, Border.BackgroundProperty, Surface);
        Trigger(template, ToggleButton.IsCheckedProperty, true, Border.BorderBrushProperty, Accent);
        Decorate(template);
        style.Setters.Add(new Setter(Control.TemplateProperty, template));
        return style;
    }

    private Style ListStyle()
    {
        var style = new Style(typeof(ListBox));
        style.Setters.Add(new Setter(ScrollViewer.HorizontalScrollBarVisibilityProperty, ScrollBarVisibility.Auto));
        var border = Chrome(12);
        var scroll = new FrameworkElementFactory(typeof(ScrollViewer));
        scroll.SetValue(ScrollViewer.CanContentScrollProperty, true);
        Bind(scroll, ScrollViewer.HorizontalScrollBarVisibilityProperty, ScrollViewer.HorizontalScrollBarVisibilityProperty);
        scroll.SetValue(ScrollViewer.VerticalScrollBarVisibilityProperty, ScrollBarVisibility.Auto);
        scroll.AppendChild(new FrameworkElementFactory(typeof(ItemsPresenter)));
        border.AppendChild(scroll);
        style.Setters.Add(new Setter(Control.TemplateProperty, new ControlTemplate(typeof(ListBox)) { VisualTree = border }));
        return style;
    }

    private Style ListItemStyle()
    {
        var style = new Style(typeof(ListBoxItem));
        style.Setters.Add(new Setter(Control.PaddingProperty, new Thickness(12, 9, 12, 9)));
        style.Setters.Add(new Setter(FrameworkElement.MarginProperty, new Thickness(3, 1, 3, 1)));
        style.Setters.Add(new Setter(Control.BackgroundProperty, Brushes.Transparent));
        style.Setters.Add(new Setter(Control.BorderBrushProperty, Brushes.Transparent));
        style.Setters.Add(new Setter(Control.BorderThicknessProperty, new Thickness(1)));
        style.Setters.Add(new Setter(Control.HorizontalContentAlignmentProperty, HorizontalAlignment.Stretch));
        style.Setters.Add(new Setter(Control.VerticalContentAlignmentProperty, VerticalAlignment.Center));
        var template = ContentTemplate(typeof(ListBoxItem), radius: 8);
        Trigger(template, UIElement.IsMouseOverProperty, true, Border.BackgroundProperty, Panel);
        Trigger(template, ListBoxItem.IsSelectedProperty, true, Border.BackgroundProperty, Surface);
        Trigger(template, ListBoxItem.IsSelectedProperty, true, Border.BorderBrushProperty, Accent);
        Decorate(template);
        style.Setters.Add(new Setter(Control.TemplateProperty, template));
        return style;
    }

    private Style InputStyle()
    {
        var style = new Style(typeof(TextBox));
        var border = Chrome(11);
        var scroll = new FrameworkElementFactory(typeof(ScrollViewer), "PART_ContentHost");
        scroll.SetValue(UIElement.FocusableProperty, false);
        // TextBox transfers Padding to its content host.
        border.SetValue(Border.PaddingProperty, new Thickness(0));
        border.AppendChild(scroll);
        var template = new ControlTemplate(typeof(TextBox)) { VisualTree = border };
        Decorate(template);
        style.Setters.Add(new Setter(Control.TemplateProperty, template));
        return style;
    }

    private Style ToggleStyle()
    {
        var style = new Style(typeof(CheckBox));
        var border = Chrome(11);
        var row = new FrameworkElementFactory(typeof(DockPanel));
        row.SetValue(DockPanel.LastChildFillProperty, true);
        var track = new FrameworkElementFactory(typeof(Border), "Track");
        track.SetValue(DockPanel.DockProperty, Dock.Right);
        track.SetValue(FrameworkElement.WidthProperty, 39d);
        track.SetValue(FrameworkElement.HeightProperty, 22d);
        track.SetValue(FrameworkElement.VerticalAlignmentProperty, VerticalAlignment.Center);
        track.SetValue(FrameworkElement.MarginProperty, new Thickness(12, 0, 0, 0));
        track.SetValue(Border.BackgroundProperty, Inset);
        track.SetValue(Border.BorderBrushProperty, Line);
        track.SetValue(Border.BorderThicknessProperty, new Thickness(1));
        track.SetValue(Border.CornerRadiusProperty, new CornerRadius(11));
        var thumb = new FrameworkElementFactory(typeof(Border), "Thumb");
        thumb.SetValue(FrameworkElement.WidthProperty, 12d);
        thumb.SetValue(FrameworkElement.HeightProperty, 12d);
        thumb.SetValue(FrameworkElement.MarginProperty, new Thickness(4, 0, 4, 0));
        thumb.SetValue(FrameworkElement.VerticalAlignmentProperty, VerticalAlignment.Center);
        thumb.SetValue(FrameworkElement.HorizontalAlignmentProperty, HorizontalAlignment.Left);
        thumb.SetValue(Border.BackgroundProperty, Muted);
        thumb.SetValue(Border.CornerRadiusProperty, new CornerRadius(6));
        track.AppendChild(thumb);
        row.AppendChild(track);
        row.AppendChild(Presenter());
        border.AppendChild(row);
        var template = new ControlTemplate(typeof(CheckBox)) { VisualTree = border };
        Trigger(template, UIElement.IsMouseOverProperty, true, Border.BackgroundProperty, Surface);
        Trigger(template, ToggleButton.IsCheckedProperty, true, Border.BackgroundProperty, Action, "Track");
        Trigger(template, ToggleButton.IsCheckedProperty, true, Border.BackgroundProperty, OnAction, "Thumb");
        Trigger(template, ToggleButton.IsCheckedProperty, true, FrameworkElement.HorizontalAlignmentProperty, HorizontalAlignment.Right, "Thumb");
        Decorate(template);
        style.Setters.Add(new Setter(Control.TemplateProperty, template));
        return style;
    }

    private void Decorate(ControlTemplate template)
    {
        Trigger(template, UIElement.IsKeyboardFocusWithinProperty, true, Border.BorderBrushProperty, Accent);
        Trigger(template, UIElement.IsEnabledProperty, false, UIElement.OpacityProperty, .45d);
    }

    private static void Trigger(ControlTemplate template, DependencyProperty condition, object value,
        DependencyProperty property, object result, string target = "Chrome")
    {
        var trigger = new Trigger { Property = condition, Value = value };
        trigger.Setters.Add(new Setter(property, result, target));
        template.Triggers.Add(trigger);
    }

    private static ControlTemplate ContentTemplate(System.Type type, double radius)
    {
        var border = Chrome(radius);
        border.AppendChild(Presenter());
        return new ControlTemplate(type) { VisualTree = border };
    }

    private static FrameworkElementFactory Chrome(double radius)
    {
        var border = new FrameworkElementFactory(typeof(Border), "Chrome");
        border.SetValue(Border.CornerRadiusProperty, new CornerRadius(radius));
        Bind(border, Border.BackgroundProperty, Control.BackgroundProperty);
        Bind(border, Border.BorderBrushProperty, Control.BorderBrushProperty);
        Bind(border, Border.BorderThicknessProperty, Control.BorderThicknessProperty);
        Bind(border, Border.PaddingProperty, Control.PaddingProperty);
        return border;
    }

    private static FrameworkElementFactory Presenter()
    {
        var content = new FrameworkElementFactory(typeof(ContentPresenter));
        content.SetValue(ContentPresenter.RecognizesAccessKeyProperty, true);
        Bind(content, ContentPresenter.ContentProperty, ContentControl.ContentProperty);
        Bind(content, ContentPresenter.ContentTemplateProperty, ContentControl.ContentTemplateProperty);
        Bind(content, FrameworkElement.HorizontalAlignmentProperty, Control.HorizontalContentAlignmentProperty);
        Bind(content, FrameworkElement.VerticalAlignmentProperty, Control.VerticalContentAlignmentProperty);
        return content;
    }

    private static void Bind(FrameworkElementFactory element, DependencyProperty target, DependencyProperty source) =>
        element.SetBinding(target, new Binding { Path = new PropertyPath(source), RelativeSource = RelativeSource.TemplatedParent });
}

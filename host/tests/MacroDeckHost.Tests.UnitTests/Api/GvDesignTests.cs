using MacroDeckHost.Api.Controllers;

namespace MacroDeckHost.Tests.UnitTests.Api;

public class GvDesignTests
{
    [Test]
    public void OnlyValidBoardDesignsCanBeShared()
    {
        var valid = (from theme in Enumerable.Range(0, 4)
                     from cols in new[] { 0, 3, 4, 5, 6 }
                     from motion in Enumerable.Range(0, 3)
                     select theme * 100 + cols * 10 + motion).ToHashSet();
        for (int i = -1; i <= 400; i++)
            Assert.That(GvDesign.Parse(i.ToString(global::System.Globalization.CultureInfo.InvariantCulture)), Is.EqualTo(valid.Contains(i) ? (int?)i : null));
        foreach (var text in new[] { "", " 1", "+1", "1\n", "0000", "abc" })
            Assert.That(GvDesign.Parse(text), Is.Null);
    }
}

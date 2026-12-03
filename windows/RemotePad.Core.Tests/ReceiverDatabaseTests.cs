using Microsoft.Data.Sqlite;
using RemotePad.Core.Storage;
using Xunit;

namespace RemotePad.Core.Tests;

public sealed class ReceiverDatabaseTests
{
    [Fact]
    public void AssignsFourUniqueSlots_And_ReusesSameDeviceIdempotently()
    {
        using var db = new ReceiverDatabase();

        var s1 = db.CreateOrReuseSession("phone-1", "Pixel 8", "wifi", null, "xbox360");
        var s2 = db.CreateOrReuseSession("phone-2", "Galaxy S24", "usb", null, "xbox360");
        var s3 = db.CreateOrReuseSession("phone-3", "OnePlus 12", "wifi", null, "xbox360");
        var s4 = db.CreateOrReuseSession("phone-4", "Nothing 2", "wifi", null, "xbox360");

        Assert.Equal(1, s1.PlayerSlot);
        Assert.Equal(2, s2.PlayerSlot);
        Assert.Equal(3, s3.PlayerSlot);
        Assert.Equal(4, s4.PlayerSlot);
        Assert.Equal(4, db.CountActiveSessions());

        // Reconnect same device reuses slot 2 instead of failing
        var reconnect = db.CreateOrReuseSession("phone-2", "Galaxy S24", "wifi", null, "xbox360");
        Assert.Equal(s2.SessionId, reconnect.SessionId);
        Assert.Equal(2, reconnect.PlayerSlot);

        // Fifth distinct phone must be rejected
        Assert.Throws<InvalidOperationException>(() =>
            db.CreateOrReuseSession("phone-5", "Extra Phone", "wifi", null, "xbox360"));
    }

    [Fact]
    public void SqlitePartialUniqueIndex_RejectsDuplicateActiveSlot()
    {
        using var db = new ReceiverDatabase();
        db.InsertRawSessionForTest("s1", "dev-1", 1, "connected");
        Assert.Throws<SqliteException>(() =>
            db.InsertRawSessionForTest("s2", "dev-2", 1, "connected"));
    }
}

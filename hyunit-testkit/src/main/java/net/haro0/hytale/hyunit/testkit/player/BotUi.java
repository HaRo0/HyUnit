package net.haro0.hytale.hyunit.testkit.player;

import com.hypixel.hytale.protocol.Packet;
import com.hypixel.hytale.protocol.packets.interface_.ChapterRewardsPageResult;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageEvent;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageEventType;
import com.hypixel.hytale.protocol.packets.interface_.DismissServersidePage;
import com.hypixel.hytale.protocol.packets.interface_.ExecuteServersideHudCommand;
import com.hypixel.hytale.protocol.packets.interface_.ExecuteServersidePageCommand;
import com.hypixel.hytale.protocol.packets.interface_.PortalActivePageResult;
import com.hypixel.hytale.protocol.packets.interface_.PortalSummonPageResult;
import com.hypixel.hytale.protocol.packets.interface_.UIDataValue;
import com.hypixel.hytale.protocol.packets.window.ClientOpenWindow;
import com.hypixel.hytale.protocol.packets.window.CloseWindow;
import com.hypixel.hytale.protocol.packets.window.SelectSlotAction;
import com.hypixel.hytale.protocol.packets.window.SendWindowAction;
import com.hypixel.hytale.protocol.packets.window.WindowAction;
import com.hypixel.hytale.protocol.packets.window.WindowType;
import net.haro0.hytale.hyunit.testkit.Sends;
import net.haro0.hytale.hyunit.testkit.Uncalibrated;
import net.haro0.hytale.hyunit.testkit.units.PageEvent;
import net.haro0.hytale.hyunit.testkit.units.WindowKind;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;

/**
 * The typed sends for surfaces the server puts on screen, reached from {@link TestPlayer#ui()}.
 *
 * <p>Windows and server-defined pages are grouped together because both are opened by the server
 * and addressed by an id it assigned, rather than by anything the client owns. That id is why
 * nothing here is a semantic action: a player cannot express a window id, only act inside a window
 * the server already opened.
 */
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
public final class BotUi {

    private final TestPlayer player;

    /**
     * Asks the server to open a window.
     *
     * <p>Not marked a semantic action: the window kind is a protocol enum, and there is no world
     * unit that stands in for it.
     *
     * @param type which kind of window
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(ClientOpenWindow.class)
    @Uncalibrated(area = "inventory")
    public TestPlayer openWindow(WindowKind type) throws Exception {
        ClientOpenWindow open = new ClientOpenWindow();
        open.type = WindowType.fromValue(type.wireValue());
        return send(open);
    }

    /**
     * Closes an open window.
     *
     * @param windowId the window's id, as the server assigned it
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(CloseWindow.class)
    @Uncalibrated(area = "inventory")
    public TestPlayer closeWindow(int windowId) throws Exception {
        CloseWindow close = new CloseWindow();
        close.id = windowId;
        return send(close);
    }

    /**
     * Performs an action inside an open window — crafting, sorting, selecting a slot.
     *
     * @param windowId the window to act on
     * @param action what to do
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(SendWindowAction.class)
    @Uncalibrated(area = "inventory")
    public TestPlayer sendWindowAction(int windowId, WindowAction action) throws Exception {
        SendWindowAction packet = new SendWindowAction();
        packet.id = windowId;
        packet.action = action;
        return send(packet);
    }

    /**
     * Selects a slot inside an open window, which is {@link #sendWindowAction} with the one action
     * that needs no fields beyond the slot.
     *
     * @param windowId the window
     * @param slot the slot within it
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(SendWindowAction.class)
    @Uncalibrated(area = "inventory")
    public TestPlayer clickWindowSlot(int windowId, int slot) throws Exception {
        SelectSlotAction select = new SelectSlotAction();
        select.slot = slot;
        return sendWindowAction(windowId, select);
    }

    /**
     * Reports something that happened on a server-defined UI page.
     *
     * @param type what happened
     * @param data the payload the page attaches to it
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(CustomPageEvent.class)
    @Uncalibrated(area = "interaction")
    public TestPlayer customPageEvent(PageEvent type, String data) throws Exception {
        CustomPageEvent event = new CustomPageEvent();
        event.type = CustomPageEventType.fromValue(type.wireValue());
        event.data = data;
        return send(event);
    }

    /**
     * Runs a command a server-defined UI page exposes.
     *
     * @param pageId the page
     * @param commandId the command on it
     * @param param the command's argument, or null when it takes none
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(ExecuteServersidePageCommand.class)
    @Uncalibrated(area = "interaction")
    public TestPlayer executePageCommand(String pageId, String commandId, UiValue param)
            throws Exception {
        ExecuteServersidePageCommand execute = new ExecuteServersidePageCommand();
        execute.id = pageId;
        execute.commandId = commandId;
        execute.param = UiValue.toProtocol(param);
        return send(execute);
    }

    /**
     * Closes a server-defined UI page from the client's side, so the server runs its teardown.
     *
     * <p>The server ignores it unless {@code pageId} names the page it has open and that page can
     * be closed.
     *
     * @param pageId the page
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(DismissServersidePage.class)
    @Uncalibrated(area = "interaction")
    public TestPlayer dismissPage(String pageId) throws Exception {
        return send(new DismissServersidePage(pageId));
    }

    /**
     * Runs a command a server-defined HUD widget exposes. The server ignores it unless the widget
     * is shown to this player.
     *
     * @param widgetId the widget
     * @param commandId the command on it
     * @param param the command's argument, or null when it takes none
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(ExecuteServersideHudCommand.class)
    @Uncalibrated(area = "interaction")
    public TestPlayer executeHudCommand(String widgetId, String commandId, UiValue param)
            throws Exception {
        return send(new ExecuteServersideHudCommand(widgetId, commandId, UiValue.toProtocol(param)));
    }

    /**
     * Answers the chapter rewards page. The server ignores it unless that page is open.
     *
     * @param leave true runs the page's success interaction on its block, false its fail one
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(ChapterRewardsPageResult.class)
    @Uncalibrated(area = "interaction")
    public TestPlayer answerChapterRewards(boolean leave) throws Exception {
        return send(new ChapterRewardsPageResult(leave));
    }

    /**
     * Answers a portal summon page. The server ignores it unless that page is open under
     * {@code promptId}.
     *
     * @param promptId the id the server opened the page with
     * @param summon true to summon the portal, false only to close the page
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(PortalSummonPageResult.class)
    @Uncalibrated(area = "interaction")
    public TestPlayer answerPortalSummon(int promptId, boolean summon) throws Exception {
        return send(new PortalSummonPageResult(promptId, summon));
    }

    /**
     * Answers an active portal's page. The server ignores it unless that page is open under
     * {@code promptId}.
     *
     * @param promptId the id the server opened the page with
     * @param closePortal true to close the portal, false only to close the page
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(PortalActivePageResult.class)
    @Uncalibrated(area = "interaction")
    public TestPlayer answerPortalActive(int promptId, boolean closePortal) throws Exception {
        return send(new PortalActivePageResult(promptId, closePortal));
    }

    private TestPlayer send(Packet packet) throws Exception {
        player.send(packet);
        return player;
    }
}

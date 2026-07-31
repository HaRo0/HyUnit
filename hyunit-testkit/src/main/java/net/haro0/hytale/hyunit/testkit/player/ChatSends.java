package net.haro0.hytale.hyunit.testkit.player;

import com.hypixel.hytale.protocol.Packet;
import com.hypixel.hytale.protocol.packets.interface_.ArgValuesRequest;
import com.hypixel.hytale.protocol.packets.interface_.ChatMessage;
import com.hypixel.hytale.protocol.packets.interface_.CommandSuggestionsRequest;
import com.hypixel.hytale.protocol.packets.interface_.UpdateLanguage;
import net.haro0.hytale.hyunit.testkit.Sends;
import net.haro0.hytale.hyunit.testkit.Uncalibrated;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;

/**
 * The typed chat and command sends, reached from {@link TestPlayer#chat()}.
 *
 * <p>Commands travel as chat: a message starting with {@code /} is a command, which is why the
 * completion requests belong here rather than on a surface of their own.
 */
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
public final class ChatSends {

    private final TestPlayer player;

    /**
     * Sends chat as this player. A message starting with {@code /} runs a command.
     *
     * @param message what to say
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(ChatMessage.class)
    @Uncalibrated(area = "chat")
    public TestPlayer say(String message) throws Exception {
        return send(new ChatMessage(message));
    }

    /**
     * Asks for completions of a partially typed command.
     *
     * @param command the command line so far
     * @param cursorPosition where the caret sits within it
     * @param selectedVariant which overload the client has highlighted
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(CommandSuggestionsRequest.class)
    @Uncalibrated(area = "chat")
    public TestPlayer requestCommandSuggestions(String command, int cursorPosition,
                                                int selectedVariant) throws Exception {
        CommandSuggestionsRequest request = new CommandSuggestionsRequest();
        request.command = command;
        request.cursorPosition = cursorPosition;
        request.selectedVariant = selectedVariant;
        return send(request);
    }

    /**
     * Asks the server what values a command argument accepts, which is how the client fills in
     * suggestions for a server-defined argument type.
     *
     * @param argTypeId the argument type being completed
     * @param partial what has been typed so far
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(ArgValuesRequest.class)
    @Uncalibrated(area = "chat")
    public TestPlayer requestArgValues(String argTypeId, String partial) throws Exception {
        ArgValuesRequest request = new ArgValuesRequest();
        request.argTypeId = argTypeId;
        request.partial = partial;
        return send(request);
    }

    /**
     * Tells the server which language the client is displaying, so server messages come back
     * translated to match.
     *
     * @param language a language tag such as {@code en_US}
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(UpdateLanguage.class)
    @Uncalibrated(area = "chat")
    public TestPlayer updateLanguage(String language) throws Exception {
        UpdateLanguage update = new UpdateLanguage();
        update.language = language;
        return send(update);
    }

    private TestPlayer send(Packet packet) throws Exception {
        player.send(packet);
        return player;
    }
}

package free.minced.systems.command;

import free.minced.primary.IHolder;
import free.minced.primary.chat.ChatHandler;
import free.minced.systems.command.api.CommandInfo;

public abstract class Command implements IHolder {
    private final String displayName;
    private final String description;
    private final String[] aliases;
    private final CommandInfo annotation = this.getClass().getAnnotation(CommandInfo.class);

    public Command() {
        this.displayName = annotation.name();
        this.description = annotation.description();
        this.aliases = annotation.aliases();
    }

    public abstract void execute(String[] args);

    /**
     * Отправляет сообщение об ошибке в чат
     */
    protected final void error() {
        ChatHandler.display(ChatHandler.line(ChatHandler.ERR, "That\'s not how this command is used."));
    }

    /**
     * Отправляет сообщение об ошибке с правильным вариантом использования команды
     */
    protected final void error(String usage) {
        error();
        ChatHandler.display(ChatHandler.line(ChatHandler.NOTE, "Usage: ", ChatHandler.CMD, usage));
    }

    /**
     * Используется для упрощенного доступа к утилке
     * @param message сообщение, которое будет отправлено
     */
    protected final void send(String message) {
        ChatHandler.display(message);
    }

    public String getDisplayName() {
        return this.displayName;
    }

    public String getDescription() {
        return this.description;
    }

    public String[] getAliases() {
        return this.aliases;
    }

    public CommandInfo getAnnotation() {
        return this.annotation;
    }
}

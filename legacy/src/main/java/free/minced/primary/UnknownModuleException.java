package free.minced.primary;

import free.minced.primary.chat.ChatHandler;

public class UnknownModuleException extends RuntimeException {

    private final String moduleName;

    public UnknownModuleException(String moduleName) {
        super(String.format("%s is not found!", moduleName));
        this.moduleName = moduleName;
    }

    public void display() {
        ChatHandler.display(String.format("%s is not found!", moduleName) + ", sorry dude for the inconvenience");
    }

}
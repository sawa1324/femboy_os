#ifndef FEMBOY_SHELL_H
#define FEMBOY_SHELL_H

void shell_init(void);
void shell_handle_line(const char *line);
void shell_history_add(const char *line);

#endif

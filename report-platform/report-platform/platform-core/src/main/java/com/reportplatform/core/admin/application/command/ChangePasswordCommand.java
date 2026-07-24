package com.reportplatform.core.admin.application.command;

import java.util.UUID;

public record ChangePasswordCommand(UUID adminId, String currentRawPassword, String newRawPassword) {}

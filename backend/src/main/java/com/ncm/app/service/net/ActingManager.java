package com.ncm.app.service.net;

import com.ncm.app.config.security.AccountName;
import java.util.UUID;

/** A manager who changes something of this Group. */
record ActingManager(UUID groupId, AccountName user) {}

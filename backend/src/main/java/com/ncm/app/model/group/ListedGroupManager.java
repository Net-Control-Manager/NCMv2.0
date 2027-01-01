package com.ncm.app.model.group;

import com.ncm.app.model.account.UserAccount;

/** A manager of a Group with their account. */
public record ListedGroupManager(GroupManager manager, UserAccount user) {}

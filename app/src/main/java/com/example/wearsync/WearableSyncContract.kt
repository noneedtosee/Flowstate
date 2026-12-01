package com.example.wearsync

object WearableSyncContract {
    const val PATH_SYNC_STATE = "/flowstate/sync_state"
    const val PATH_WATCH_COMMAND = "/flowstate/watch_command"
    const val PATH_WATCH_SYNC_UPLOAD = "/flowstate/watch_upload"

    const val KEY_STATE_JSON = "state_json"
    const val KEY_UPDATED_AT = "updated_at"

    const val CMD_START_PREFIX = "START_FOCUS:"
    const val CMD_PAUSE = "PAUSE_FOCUS"
    const val CMD_RESUME = "RESUME_FOCUS"
    const val CMD_STOP = "STOP_FOCUS"
    const val CMD_CLAIM_CHECKIN = "CLAIM_CHECKIN"
    const val CMD_REQUEST_SYNC = "REQUEST_SYNC"
}

package vn.hcmus.uniflow.core.firebase

import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.functions.HttpsCallableReference
import vn.hcmus.uniflow.BuildConfig
import java.net.URL

class ProjectTransferException(val code: com.google.firebase.functions.FirebaseFunctionsException.Code) :
    java.io.IOException("Project file transfer failed")

/** Firebase Auth and callable errors stay consistent across the two server hosts. */
fun FirebaseFunctions.projectCallable(name: String): HttpsCallableReference {
    require(name in setOf("projectCommand", "projectP1Command", "createInvite", "respondInvite",
        "analyzeAssignment", "draftMeetingMinutes", "draftNewProject", "publishMeetingMinutes", "projectFileCommand", "projectGithubCommand",
        "projectDiscordCommand", "projectMeetingToken"))
    return if (BuildConfig.USE_SUPABASE_PROJECT_BACKEND)
        getHttpsCallableFromUrl(URL("${BuildConfig.SUPABASE_URL}/functions/v1/project-api/$name"))
    else getHttpsCallable(name)
}

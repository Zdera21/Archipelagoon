package archipelagoon.ap.events;

import archipelagoon.ap.APContext;
import archipelagoon.ap.APClient;
import archipelagoon.ap.mapping.LocationState;
import io.github.archipelagomw.events.ArchipelagoEventListener;
import io.github.archipelagomw.events.LocationInfoEvent;
import io.github.archipelagomw.parts.NetworkItem;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class LocationInfoListener {
  @ArchipelagoEventListener
  public void onLocationInfoEvent(final LocationInfoEvent event) {
    final APContext context = APContext.getContext();
    if(context.areLocationsInitialized()) {
      return;
    }

    final List<LocationState> locationList = new ArrayList<>();
    final Set<Long> checkedLocations = APClient.client.getLocationManager().getCheckedLocations();

    for(final NetworkItem item : event.locations) {
      final boolean applied = checkedLocations.contains(item.locationID);
      final LocationState locationState = new LocationState(item, applied);
      locationList.add(locationState);
    }

    context.setLocationStates(locationList);
    context.setLocationsInitialized();
  }
}

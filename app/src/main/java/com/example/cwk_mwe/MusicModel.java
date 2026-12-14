package com.example.cwk_mwe;
import android.os.Parcel;
import android.os.Parcelable;

public class MusicModel implements Parcelable {
    private final String title;
    private final int resourceId;
    private final int duration;
    private final String filePath;
    private final String artist;
    private final long albumId;

    public MusicModel(String title, String filePath, int duration, String artist, long albumId) {
        this.title = title;
        this.filePath = filePath;
        this.duration = duration;
        this.artist = artist;
        this.albumId = albumId;
        this.resourceId = -1;
    }

    protected MusicModel(Parcel in) {
        title = in.readString();
        resourceId = in.readInt();
        duration = in.readInt();
        filePath = in.readString();
        artist = in.readString();
        albumId = in.readLong();
    }

    public static final Creator<MusicModel> CREATOR = new Creator<MusicModel>() {
        @Override
        public MusicModel createFromParcel(Parcel in) {
            return new MusicModel(in);
        }

        @Override
        public MusicModel[] newArray(int size) {
            return new MusicModel[size];
        }
    };

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(title);
        dest.writeInt(resourceId);
        dest.writeInt(duration);
        dest.writeString(filePath);
        dest.writeString(artist);
        dest.writeLong(albumId);
    }

    public String getTitle() {
        return title;
    }

    public int getResourceId() {
        return resourceId;
    }

    public int getDuration() {
        return duration;
    }

    public String getFilePath() {
        return filePath;
    }

    public String getArtist() {
        return artist;
    }


    public boolean isFileBased() {
        return filePath != null && !filePath.isEmpty();
    }

    public String getUniqueId() {
        if (isFileBased()) {
            return "file_" + filePath.hashCode();
        } else {
            return "res_" + resourceId;
        }
    }
}

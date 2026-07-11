import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../dart_models/user_model.dart';
import 'repository_interface.dart';

// Provide a mock repository provider for the Clean Architecture dependency injection
final repositoryProvider = Provider<IVibeRepository>((ref) {
  throw UnimplementedError('Please override this provider with a real implementation in your app.');
});

class UserState {
  final List<UserModel> users;
  final UserModel? currentUser;
  final bool isLoading;
  final String? errorMessage;

  UserState({
    this.users = const [],
    this.currentUser,
    this.isLoading = false,
    this.errorMessage,
  });

  UserState copyWith({
    List<UserModel>? users,
    UserModel? currentUser,
    bool? isLoading,
    String? errorMessage,
  }) {
    return UserState(
      users: users ?? this.users,
      currentUser: currentUser ?? this.currentUser,
      isLoading: isLoading ?? this.isLoading,
      errorMessage: errorMessage ?? this.errorMessage,
    );
  }
}

class UserNotifier extends StateNotifier<UserState> {
  final IVibeRepository _repository;

  UserNotifier(this._repository) : super(UserState());

  // Fetch all users
  Future<void> fetchUsers() async {
    state = state.copyWith(isLoading: true, errorMessage: null);
    try {
      final users = await _repository.fetchUsers();
      state = state.copyWith(users: users, isLoading: false);
    } catch (e) {
      state = state.copyWith(isLoading: false, errorMessage: e.toString());
    }
  }

  // Fetch a specific user and optionally set as currentUser
  Future<void> fetchUser(String id, {bool setCurrent = false}) async {
    state = state.copyWith(isLoading: true, errorMessage: null);
    try {
      final user = await _repository.fetchUser(id);
      final updatedUsers = state.users.map((u) => u.id == id ? user : u).toList();
      if (!updatedUsers.any((u) => u.id == id)) {
        updatedUsers.add(user);
      }
      state = state.copyWith(
        users: updatedUsers,
        currentUser: setCurrent ? user : state.currentUser,
        isLoading: false,
      );
    } catch (e) {
      state = state.copyWith(isLoading: false, errorMessage: e.toString());
    }
  }

  // Update a user in repository and local state
  Future<void> updateUser(UserModel user) async {
    state = state.copyWith(isLoading: true, errorMessage: null);
    try {
      await _repository.updateUser(user);
      final updatedUsers = state.users.map((u) => u.id == user.id ? user : u).toList();
      final isCurrent = state.currentUser?.id == user.id;
      state = state.copyWith(
        users: updatedUsers,
        currentUser: isCurrent ? user : state.currentUser,
        isLoading: false,
      );
    } catch (e) {
      state = state.copyWith(isLoading: false, errorMessage: e.toString());
    }
  }

  // Toggle follow status
  Future<void> toggleFollow(String currentUserId, String targetUserId) async {
    try {
      // Optimistic update
      final updatedUsers = state.users.map((user) {
        if (user.id == targetUserId) {
          final isFollowingNew = !user.isFollowing;
          final followersCountNew = isFollowingNew ? user.followersCount + 1 : user.followersCount - 1;
          return user.copyWith(
            isFollowing: isFollowingNew,
            followersCount: followersCountNew,
          );
        }
        if (user.id == currentUserId) {
          final isFollowingTarget = state.users.firstWhere((u) => u.id == targetUserId).isFollowing;
          final followingCountNew = isFollowingTarget ? user.followingCount - 1 : user.followingCount + 1;
          return user.copyWith(followingCount: followingCountNew);
        }
        return user;
      }).toList();

      UserModel? updatedCurrentUser = state.currentUser;
      if (updatedCurrentUser != null) {
        if (updatedCurrentUser.id == currentUserId) {
          final isFollowingTarget = state.users.firstWhere((u) => u.id == targetUserId).isFollowing;
          final followingCountNew = isFollowingTarget ? updatedCurrentUser.followingCount - 1 : updatedCurrentUser.followingCount + 1;
          updatedCurrentUser = updatedCurrentUser.copyWith(followingCount: followingCountNew);
        } else if (updatedCurrentUser.id == targetUserId) {
          final isFollowingNew = !updatedCurrentUser.isFollowing;
          final followersCountNew = isFollowingNew ? updatedCurrentUser.followersCount + 1 : updatedCurrentUser.followersCount - 1;
          updatedCurrentUser = updatedCurrentUser.copyWith(
            isFollowing: isFollowingNew,
            followersCount: followersCountNew,
          );
        }
      }

      state = state.copyWith(users: updatedUsers, currentUser: updatedCurrentUser);

      // Perform repository call
      await _repository.toggleFollow(currentUserId, targetUserId);
    } catch (e) {
      // Revert or log error (for simplicity, we set error state here)
      state = state.copyWith(errorMessage: 'Gagal memperbarui status mengikuti: ${e.toString()}');
      // Fetch users again to sync correct state
      fetchUsers();
    }
  }
}

// Global provider for UserNotifier
final userProvider = StateNotifierProvider<UserNotifier, UserState>((ref) {
  final repository = ref.watch(repositoryProvider);
  return UserNotifier(repository);
});
